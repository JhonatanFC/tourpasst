package com.example.mapa;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class ForgotPasswordActivity extends AppCompatActivity {

    private TextInputEditText edtEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        // Flecha para regresar (requería en todas menos login)
        MaterialToolbar topAppBar = findViewById(R.id.topAppBar);
        if (topAppBar != null) {
            topAppBar.setNavigationOnClickListener(v ->
                    getOnBackPressedDispatcher().onBackPressed());
        }

        edtEmail = findViewById(R.id.edtEmail);
        MaterialButton btn = findViewById(R.id.btnSend);

        // Prefill si lo envías desde LoginActivity con putExtra("email", valor)
        String prefill = getIntent().getStringExtra("email");
        if (prefill != null) edtEmail.setText(prefill);

        btn.setOnClickListener(v -> {
            String email = edtEmail.getText() == null ? "" : edtEmail.getText().toString().trim();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                edtEmail.setError("Email inválido");
                edtEmail.requestFocus();
                return;
            }
            // Aquí harías tu flujo real de envío
            Toast.makeText(this, "Te enviamos un enlace (demo) a " + email, Toast.LENGTH_SHORT).show();
            finish(); // volver a la pantalla anterior
        });
    }
}
