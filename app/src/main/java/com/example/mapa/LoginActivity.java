package com.example.mapa;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;



public class LoginActivity extends AppCompatActivity {

    // Credenciales fijas para entrar
    private static final String DEMO_USER = "viajero";
    private static final String DEMO_PASS = "tourpasst";

    private TextInputLayout tilUser, tilPass;
    private TextInputEditText edtUser, edtPass;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Splash nativo (Android 12+ y compat)
        SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        tilUser = findViewById(R.id.tilUser);
        tilPass = findViewById(R.id.tilPass);
        edtUser = findViewById(R.id.edtUser);
        edtPass = findViewById(R.id.edtPass);

        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        MaterialButton btnCreate = findViewById(R.id.btnCreate);
        TextView tvForgot = findViewById(R.id.tvForgot);

        btnLogin.setOnClickListener(v -> doLogin());
        btnCreate.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        tvForgot.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));
    }

    private void doLogin() {
        tilUser.setError(null);
        tilPass.setError(null);

        String u = edtUser.getText() == null ? "" : edtUser.getText().toString().trim();
        String p = edtPass.getText() == null ? "" : edtPass.getText().toString();

        if (u.isEmpty()) { tilUser.setError("Ingresa tu usuario"); return; }
        if (p.isEmpty()) { tilPass.setError("Ingresa tu contraseña"); return; }

        if (u.equalsIgnoreCase(DEMO_USER) && p.equals(DEMO_PASS)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show();
        }
    }


}
