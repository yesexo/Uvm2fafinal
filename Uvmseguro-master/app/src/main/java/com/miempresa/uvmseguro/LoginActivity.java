package com.miempresa.uvmseguro;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);

        // 🔒 AQUÍ SE VERIFICA EL ESTADO DE SESIÓN (SI FALTA EL 2FA REDIRIGE A TWOFACTORACTIVITY)
        SessionManager.SessionState state = sessionManager.getSessionState();
        if (state == SessionManager.SessionState.FULLY_AUTHENTICATED) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        } else if (state == SessionManager.SessionState.PENDING_2FA) {
            startActivity(new Intent(this, TwoFactorActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        TextInputEditText etCorreo = findViewById(R.id.et_correo);
        TextInputEditText etPassword = findViewById(R.id.et_password);
        MaterialButton btnIngresar = findViewById(R.id.btn_ingresar);
        MaterialButton btnIrRegistro = findViewById(R.id.btn_ir_registro);

        btnIngresar.setOnClickListener(v -> {
            String correo = etCorreo.getText() != null ? etCorreo.getText().toString().trim() : "";
            String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

            if (correo.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Por favor ingresa tu correo y contraseña", Toast.LENGTH_SHORT).show();
                return;
            }

            // 🔒 AQUÍ VALIDA EL 1ER FACTOR (HASH SHA-256) Y CAMBIA EL ESTADO A PENDING_2FA
            if (sessionManager.validateCredentials(correo, password)) {
                sessionManager.setLoggedEmail(correo);

                // 🔑 PASO INTERMEDIO OBLIGATORIO: ESTABLECE ESTADO EN PENDING_2FA
                sessionManager.setSessionState(SessionManager.SessionState.PENDING_2FA);

                Toast.makeText(this, "Primer factor correcto. Procede a la verificación 2FA con Google Authenticator.", Toast.LENGTH_SHORT).show();

                // 🔑 AQUÍ REDIRIGE A LA PANTALLA DEL 2DO FACTOR (TWOFACTORACTIVITY)
                Intent intent = new Intent(LoginActivity.this, TwoFactorActivity.class);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Credenciales incorrectas. Verifica tu correo y contraseña.", Toast.LENGTH_LONG).show();
            }
        });

        btnIrRegistro.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }
}
