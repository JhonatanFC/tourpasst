package com.example.mapa;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText edtEmail, edtFullname, edtUsername, edtPhone, edtPass1, edtPass2;
    private AutoCompleteTextView actvNationality;
    private CheckBox cbTerms;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Flecha de regreso en la barra superior
        MaterialToolbar bar = findViewById(R.id.topAppBar);
        if (bar != null) {
            bar.setNavigationOnClickListener(v ->
                    getOnBackPressedDispatcher().onBackPressed());
        }

        // Referencias UI
        actvNationality = findViewById(R.id.actvNationality);
        edtEmail = findViewById(R.id.edtEmail);
        edtFullname = findViewById(R.id.edtFullname);
        edtUsername = findViewById(R.id.edtUsername);
        edtPhone = findViewById(R.id.edtPhone);
        edtPass1 = findViewById(R.id.edtPass1);
        edtPass2 = findViewById(R.id.edtPass2);
        cbTerms = findViewById(R.id.cbTerms);

        // Adapter para nacionalidades (dropdown)
        String[] countries = new String[]{
                "Perú", "Chile", "Colombia", "México", "España",
                "Argentina", "Ecuador", "Bolivia", "Uruguay", "Paraguay"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, countries);
        actvNationality.setAdapter(adapter);
        actvNationality.setThreshold(1);

        // Crear cuenta (demo)
        MaterialButton btnCreate = findViewById(R.id.btnCreateAccount);
        btnCreate.setOnClickListener(v -> {
            if (!validate()) return;
            Toast.makeText(this, "Cuenta creada (demo)", Toast.LENGTH_SHORT).show();
            finish(); // vuelve al Login
        });

        // (Opcional) botón Scan del pasaporte, si quieres simular
        MaterialButton btnScan = findViewById(R.id.btnScan);
        if (btnScan != null) {
            btnScan.setOnClickListener(v ->
                    Toast.makeText(this, "Escaneo (demo)", Toast.LENGTH_SHORT).show());
        }
    }

    private boolean validate() {
        String email = textOf(edtEmail);
        String fullname = textOf(edtFullname);
        String username = textOf(edtUsername);
        String phone = textOf(edtPhone);
        String pass1 = textOf(edtPass1);
        String pass2 = textOf(edtPass2);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            edtEmail.setError("Email inválido");
            edtEmail.requestFocus();
            return false;
        }
        if (fullname.isEmpty()) {
            edtFullname.setError("Requerido");
            edtFullname.requestFocus();
            return false;
        }
        if (username.isEmpty()) {
            edtUsername.setError("Requerido");
            edtUsername.requestFocus();
            return false;
        }
        if (phone.isEmpty()) {
            edtPhone.setError("Requerido");
            edtPhone.requestFocus();
            return false;
        }
        if (pass1.length() < 8) {
            edtPass1.setError("Mínimo 8 caracteres");
            edtPass1.requestFocus();
            return false;
        }
        if (!pass1.equals(pass2)) {
            edtPass2.setError("No coincide");
            edtPass2.requestFocus();
            return false;
        }
        if (cbTerms != null && !cbTerms.isChecked()) {
            Toast.makeText(this, "Debes aceptar los términos", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private static String textOf(TextInputEditText edit) {
        return edit.getText() == null ? "" : edit.getText().toString().trim();
    }
}
