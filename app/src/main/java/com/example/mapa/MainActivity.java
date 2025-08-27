package com.example.mapa;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.app.ActivityCompat;

import com.google.android.material.button.MaterialButton;

import org.osmdroid.bonuspack.kml.KmlDocument;
import org.osmdroid.bonuspack.kml.KmlFeature;
import org.osmdroid.bonuspack.kml.KmlFolder;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.FolderOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private MapView map;

    // (si luego vuelves a poner SearchView en el XML, se usará; si no, queda null y no pasa nada)
    private SearchView searchView;

    // ====== UI de filtros ======
    // Header (botones categorías):
    private MaterialButton btnSellado, btnApoyo, btnTuristico;
    // Leyenda derecha (rangos):
    private CheckBox chkTourpass, chkBuenos, chkExcelentes, chkTop20, chkMasLocales;

    // ====== KML / Overlays ======
    private final Map<String, FolderOverlay> layerOverlays = new LinkedHashMap<>();
    private BoundingBox allContentBounds;

    // ====== Marcadores + metadatos detectados ======
    private static class Meta {
        String category; // sellado/apoyo/turistico/unknown
        String rank;     // tourpass/buenos/excelentes/top20/mas/unknown
    }
    // guardamos todos los markers que encontremos en el mapa
    private final List<Marker> allMarkers = new ArrayList<>();
    // anotaciones por marcador
    private final Map<Marker, Meta> metaByMarker = new LinkedHashMap<>();

    // Ubicación (opcional)
    private static final int REQ_LOCATION = 1001;
    private MyLocationNewOverlay myLocationOverlay;

    // Marcador temporal de búsqueda (si usas SearchView)
    private Marker searchMarker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_main);

        // --- MAPA ---
        map = findViewById(R.id.map);
        map.setMultiTouchControls(true);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setUseDataConnection(true);

        // --- Bind de filtros (según tu XML) ---
        btnSellado   = findViewById(R.id.btnSellado);
        btnApoyo     = findViewById(R.id.btnApoyo);
        btnTuristico = findViewById(R.id.btnTuristico);

        chkTourpass  = findViewById(R.id.chkTourpass);
        chkBuenos    = findViewById(R.id.chkBuenos);
        chkExcelentes= findViewById(R.id.chkExcelentes);
        chkTop20     = findViewById(R.id.chkTop20);
        chkMasLocales= findViewById(R.id.chkMasLocales);

        // (por si más adelante reactivas el buscador en XML)
        // searchView   = findViewById(R.id.searchView);

        // Estado inicial: todos ON
        if (btnSellado != null)   btnSellado.setChecked(true);
        if (btnApoyo != null)     btnApoyo.setChecked(true);
        if (btnTuristico != null) btnTuristico.setChecked(true);

        if (chkTourpass != null)   chkTourpass.setChecked(true);
        if (chkBuenos != null)     chkBuenos.setChecked(true);
        if (chkExcelentes != null) chkExcelentes.setChecked(true);
        if (chkTop20 != null)      chkTop20.setChecked(true);
        if (chkMasLocales != null) chkMasLocales.setChecked(true);

        // Listeners de filtros -> aplicar
        setupFilterListeners();

        // Cargar KML y preparar capas/markers
        loadKmlAndBuildLayers("tourpasst.kml"); // pon tu archivo en assets/

        // Si decides volver a usar búsqueda:
        if (searchView != null) setupSearch();

        // Ubicación en tiempo real (opcional)
        ensureLocationPermission();
    }

    // ------------------- LISTENERS DE FILTROS -------------------
    private void setupFilterListeners() {
        // Botones header
        MaterialButton.OnCheckedChangeListener catListener = (button, isChecked) -> applyFilters();
        if (btnSellado != null)   btnSellado.addOnCheckedChangeListener(catListener);
        if (btnApoyo != null)     btnApoyo.addOnCheckedChangeListener(catListener);
        if (btnTuristico != null) btnTuristico.addOnCheckedChangeListener(catListener);

        // CheckBoxes derecha
        if (chkTourpass != null)   chkTourpass.setOnCheckedChangeListener((b, c) -> applyFilters());
        if (chkBuenos != null)     chkBuenos.setOnCheckedChangeListener((b, c) -> applyFilters());
        if (chkExcelentes != null) chkExcelentes.setOnCheckedChangeListener((b, c) -> applyFilters());
        if (chkTop20 != null)      chkTop20.setOnCheckedChangeListener((b, c) -> applyFilters());
        if (chkMasLocales != null) chkMasLocales.setOnCheckedChangeListener((b, c) -> applyFilters());
    }

    // ------------------- KML -------------------
    private void loadKmlAndBuildLayers(String assetName) {
        new Thread(() -> {
            try {
                KmlDocument kml = new KmlDocument();
                boolean ok = kml.parseKMLStream(getAssets().open(assetName), null);
                if (!ok) return;

                Map<String, FolderOverlay> built = new LinkedHashMap<>();
                buildFolderOverlaysRecursive(kml.mKmlRoot, kml, built);
                BoundingBox bb = kml.mKmlRoot.getBoundingBox();

                runOnUiThread(() -> {
                    layerOverlays.clear();
                    for (Map.Entry<String, FolderOverlay> e : built.entrySet()) {
                        String key = norm(e.getKey());
                        layerOverlays.put(key, e.getValue());
                        map.getOverlays().add(e.getValue());
                    }
                    allContentBounds = bb;
                    if (bb != null) map.zoomToBoundingBox(bb, false);

                    // Anotar marcadores con categoría/rango en base al árbol de overlays
                    metaByMarker.clear();
                    allMarkers.clear();
                    for (FolderOverlay fo : layerOverlays.values()) {
                        annotateMarkersRecursive(fo, /*inherit*/ null, null);
                    }

                    map.invalidate();
                    // aplicar filtros iniciales
                    applyFilters();
                });

            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    /**
     * Construye overlays por cada carpeta (igual que antes).
     */
    private void buildFolderOverlaysRecursive(KmlFolder folder, KmlDocument kml, Map<String, FolderOverlay> out) {
        if (folder == null || folder.mItems == null) return;

        if (folder.mName != null && !folder.mName.trim().isEmpty()) {
            FolderOverlay overlay = (FolderOverlay) folder.buildOverlay(map, null, null, kml);
            out.put(folder.mName.trim(), overlay);
        }
        for (KmlFeature f : folder.mItems) {
            if (f instanceof KmlFolder) buildFolderOverlaysRecursive((KmlFolder) f, kml, out);
        }
    }

    /**
     * Recorre un FolderOverlay y anota categoría/rango para sus marcadores según el nombre
     * de la carpeta (y de subcarpetas). Si no detecta nada, queda "unknown".
     */
    private void annotateMarkersRecursive(FolderOverlay folder, String inheritCategory, String inheritRank) {
        String thisName = ""; // nombre de esta carpeta si lo conocemos
        // Intentamos hallar el nombre original buscando la clave del map con el mismo FolderOverlay
        for (Map.Entry<String, FolderOverlay> e : layerOverlays.entrySet()) {
            if (e.getValue() == folder) { thisName = e.getKey(); break; }
        }

        String cat = inferCategory(thisName, inheritCategory);
        String rnk = inferRank(thisName, inheritRank);

        for (Overlay child : folder.getItems()) {
            if (child instanceof Marker) {
                Marker m = (Marker) child;
                // Si el título también aporta info, aprovechamos
                String titleNorm = norm(m.getTitle() == null ? "" : m.getTitle());
                String finalCat = inferCategory(titleNorm, cat);
                String finalRnk = inferRank(titleNorm, rnk);

                Meta meta = new Meta();
                meta.category = finalCat == null ? "unknown" : finalCat;
                meta.rank = finalRnk == null ? "unknown" : finalRnk;

                metaByMarker.put(m, meta);
                allMarkers.add(m);
            } else if (child instanceof FolderOverlay) {
                annotateMarkersRecursive((FolderOverlay) child, cat, rnk);
            }
        }
    }

    // Detecta categoría por texto (carpeta o título)
    private String inferCategory(String textNorm, String fallback) {
        if (textNorm == null) return fallback;
        if (textNorm.contains("sellado"))   return "sellado";
        if (textNorm.contains("apoyo"))     return "apoyo";
        if (textNorm.contains("turist"))    return "turistico"; // turistico/turísticos
        return fallback;
    }

    // Detecta rango por texto (carpeta o título)
    private String inferRank(String textNorm, String fallback) {
        if (textNorm == null) return fallback;
        if (textNorm.contains("tourpass") || textNorm.contains("tourpasst")) return "tourpass";
        if (textNorm.contains("buenos"))    return "buenos";
        if (textNorm.contains("excelente")) return "excelentes";
        if (textNorm.contains("top20"))     return "top20";
        if (textNorm.contains("mas") && textNorm.contains("local")) return "maslocales";
        if (textNorm.contains("mas") || textNorm.contains("más"))   return "mas";
        return fallback;
    }

    // ------------------- FILTRADO -------------------
    private void applyFilters() {
        // Categorías permitidas (si ninguno marcado -> todos permitidos)
        boolean selSell = btnSellado == null || btnSellado.isChecked();
        boolean selApo  = btnApoyo   == null || btnApoyo.isChecked();
        boolean selTur  = btnTuristico == null || btnTuristico.isChecked();
        boolean anyCatChecked = (btnSellado != null && btnSellado.isChecked())
                || (btnApoyo != null && btnApoyo.isChecked())
                || (btnTuristico != null && btnTuristico.isChecked());

        // Rangos permitidos (si ninguno marcado -> todos permitidos)
        boolean rTour  = chkTourpass == null   || chkTourpass.isChecked();
        boolean rBuen  = chkBuenos == null     || chkBuenos.isChecked();
        boolean rExce  = chkExcelentes == null || chkExcelentes.isChecked();
        boolean rTop20 = chkTop20 == null      || chkTop20.isChecked();
        boolean rMas   = chkMasLocales == null || chkMasLocales.isChecked();
        boolean anyRankChecked = (chkTourpass != null && chkTourpass.isChecked())
                || (chkBuenos != null && chkBuenos.isChecked())
                || (chkExcelentes != null && chkExcelentes.isChecked())
                || (chkTop20 != null && chkTop20.isChecked())
                || (chkMasLocales != null && chkMasLocales.isChecked());

        for (Marker m : allMarkers) {
            Meta meta = metaByMarker.get(m);
            if (meta == null) continue;

            boolean catOk;
            if (!anyCatChecked) {
                catOk = true; // ninguno marcado => no filtrar por categoría
            } else {
                String c = meta.category;
                catOk = ("sellado".equals(c) && selSell)
                        || ("apoyo".equals(c) && selApo)
                        || ("turistico".equals(c) && selTur)
                        || ("unknown".equals(c) && (selSell || selApo || selTur)); // markers sin categoría no se ocultan del todo
            }

            boolean rankOk;
            if (!anyRankChecked) {
                rankOk = true; // ninguno marcado => no filtrar por rango
            } else {
                String r = meta.rank;
                rankOk = ("tourpass".equals(r)   && rTour)
                        || ("buenos".equals(r)   && rBuen)
                        || ("excelentes".equals(r) && rExce)
                        || ("top20".equals(r)    && rTop20)
                        || (("mas".equals(r) || "maslocales".equals(r) || "unknown".equals(r)) && rMas);
            }

            boolean visible = catOk && rankOk;
            m.setEnabled(visible);
            m.setAlpha(visible ? 1f : 0f);
        }
        map.invalidate();
    }

    // ------------------- BÚSQUEDA (opcional, solo si tienes SearchView en el XML) -------------------
    private void setupSearch() {
        if (searchView == null) return;
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) {
                performGeocode(query);
                searchView.clearFocus();
                return true;
            }
            @Override public boolean onQueryTextChange(String newText) { return false; }
        });
    }

    private void performGeocode(String query) {
        // Puedes reusar tu implementación anterior aquí si vuelves a mostrar el SearchView
        // (omitido por brevedad)
    }

    // ------------------- Ubicación -------------------
    private void ensureLocationPermission() {
        boolean fine = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (fine || coarse) startMyLocationOverlay();
        else ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                REQ_LOCATION);
    }

    private void startMyLocationOverlay() {
        if (myLocationOverlay != null) return;
        GpsMyLocationProvider provider = new GpsMyLocationProvider(this);
        myLocationOverlay = new MyLocationNewOverlay(provider, map);
        myLocationOverlay.setDrawAccuracyEnabled(true);
        myLocationOverlay.enableMyLocation();
        myLocationOverlay.enableFollowLocation();
        map.getOverlays().add(myLocationOverlay);
        map.invalidate();
    }

    @Override public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) startMyLocationOverlay();
    }

    // ------------------- Util -------------------
    private String norm(String s) {
        if (s == null) return "";
        String noAccents = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return noAccents.trim().toLowerCase(Locale.ROOT);
    }
}
