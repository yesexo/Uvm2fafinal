package com.miempresa.uvmseguro;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class RegisterActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        sessionManager = new SessionManager(this);

        TextInputEditText etCorreo = findViewById(R.id.et_reg_correo);
        TextInputEditText etPassword = findViewById(R.id.et_reg_password);
        TextInputEditText etPasswordConfirm = findViewById(R.id.et_reg_password_confirm);
        MaterialButton btnGuardar = findViewById(R.id.btn_registrar_guardar);
        MaterialButton btnVolver = findViewById(R.id.btn_reg_volver);

        btnGuardar.setOnClickListener(v -> {
            String correo = etCorreo.getText() != null ? etCorreo.getText().toString().trim() : "";
            String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";
            String passwordConfirm = etPasswordConfirm.getText() != null ? etPasswordConfirm.getText().toString().trim() : "";

            if (correo.isEmpty() || password.isEmpty() || passwordConfirm.isEmpty()) {
                Toast.makeText(this, "Por favor completa todos los campos", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!correo.contains("@") || !correo.contains(".")) {
                Toast.makeText(this, "Ingresa un correo institucional válido", Toast.LENGTH_SHORT).show();
                return;
            }

            if (password.length() < 6) {
                Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!password.equals(passwordConfirm)) {
                Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
                return;
            }

            String secretKey = TotpUtils.generateSecretKey();
            boolean success = sessionManager.registerUser(correo, password, secretKey);

            if (success) {
                showSecretKeyDialog(correo, secretKey);
            } else {
                Toast.makeText(this, "Error al registrar la cuenta", Toast.LENGTH_SHORT).show();
            }
        });

        btnVolver.setOnClickListener(v -> finish());
    }

    private void showSecretKeyDialog(String correo, String secretKey) {
        String message = "¡Cuenta creada exitosamente!\n\n" +
                "Para configurar tu segundo factor (2FA):\n" +
                "1. Abre Google Authenticator, Microsoft Authenticator o Authy.\n" +
                "2. Selecciona 'Ingresar clave de configuración'.\n" +
                "3. Ingresa la siguiente clave secreta en la app:\n\n" +
                "Clave Secreta: " + secretKey;

        new AlertDialog.Builder(this)
                .setTitle("🔑 Configuración Google Authenticator")
                .setMessage(message)
                .setPositiveButton("Copiar Clave", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = ClipData.newPlainText("TOTP Secret Key", secretKey);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(this, "Clave copiada al portapapeles", Toast.LENGTH_SHORT).show();
                    }
                    finish();
                })
                .setNegativeButton("Cerrar", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }
}
