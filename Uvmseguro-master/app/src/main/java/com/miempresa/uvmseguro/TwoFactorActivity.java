package com.miempresa.uvmseguro;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class TwoFactorActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private TextView tvOtpTimer;
    private TextInputEditText etOtpCode;
    private MaterialButton btnVerify;
    private MaterialButton btnShowSecretHelp;
    private MaterialButton btnCancel;

    private Handler timerHandler;
    private Runnable timerRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_two_factor);

        sessionManager = new SessionManager(this);

        // 🚫 AQUÍ SE BLOQUEA EL ACCESO SI NO HA PASADO EL 1ER FACTOR (PENDING_2FA)
        if (sessionManager.getSessionState() != SessionManager.SessionState.PENDING_2FA) {
            Toast.makeText(this, "Acceso no autorizado: Inicia sesión con primer factor.", Toast.LENGTH_LONG).show();
            redirectToLogin();
            return;
        }

        tvOtpTimer = findViewById(R.id.tv_otp_timer);
        etOtpCode = findViewById(R.id.et_otp_code);
        btnVerify = findViewById(R.id.btn_verify_otp);
        btnShowSecretHelp = findViewById(R.id.btn_show_secret_help);
        btnCancel = findViewById(R.id.btn_cancel_2fa);

        // ⏱️ AQUÍ SE INICIA EL TEMPORIZADOR DE 30 SEGUNDOS DEL 2FA
        startTotp30sTimer();

        // 🔑 AQUÍ ES EL BOTÓN PARA VERIFICAR EL CÓDIGO 2FA
        btnVerify.setOnClickListener(v -> verifyOtpCode());

        // 📋 AQUÍ MUESTRA LA CLAVE SECRETA BASE32 PARA VINCULAR EN GOOGLE AUTHENTICATOR
        btnShowSecretHelp.setOnClickListener(v -> showSecretHelpDialog());

        btnCancel.setOnClickListener(v -> {
            sessionManager.logout();
            redirectToLogin();
        });
    }

    // ⏱️ AQUÍ ES EL CÁLCULO DEL TEMPORIZADOR DE 30 SEGUNDOS (RFC 6238)
    private void startTotp30sTimer() {
        timerHandler = new Handler(Looper.getMainLooper());
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                long currentSeconds = System.currentTimeMillis() / 1000;
                long secondsRemaining = 30 - (currentSeconds % 30);
                if (secondsRemaining == 30) secondsRemaining = 0;

                tvOtpTimer.setText("El ciclo de 30s se renueva en: " + secondsRemaining + "s");
                tvOtpTimer.setTextColor(secondsRemaining <= 5 ? 0xFFD32F2F : 0xFF2E7D32);

                timerHandler.postDelayed(this, 1000);
            }
        };
        timerHandler.post(timerRunnable);
    }

    // 🔑 AQUÍ SE VALIDA EL CÓDIGO DE 6 DÍGITOS DE GOOGLE AUTHENTICATOR
    private void verifyOtpCode() {
        String input = etOtpCode.getText() != null ? etOtpCode.getText().toString().trim() : "";

        if (input.isEmpty()) {
            Toast.makeText(this, "Por favor ingresa el código de 6 dígitos de Google Authenticator", Toast.LENGTH_SHORT).show();
            return;
        }

        // 🔑 AQUÍ LLAMA A LA LÓGICA 2FA TOTP EN SESSIONMANAGER
        SessionManager.OtpValidationResult result = sessionManager.validateOtpCode(input);

        switch (result) {
            case SUCCESS:
                stopTimer();
                // ✅ AQUÍ SE OTORGA EL ACCESO TOTAL (FULLY_AUTHENTICATED) AL SUPERAR EL 2FA
                sessionManager.setSessionState(SessionManager.SessionState.FULLY_AUTHENTICATED);
                Toast.makeText(this, "¡Autenticación TOTP Exitosa! Bienvenido.", Toast.LENGTH_LONG).show();

                Intent intent = new Intent(TwoFactorActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                break;

            case INVALID_CODE:
                Toast.makeText(this, "❌ Código incorrecto. Verifica el código de 6 dígitos en Google Authenticator.", Toast.LENGTH_LONG).show();
                break;

            case ALREADY_USED:
                Toast.makeText(this, "🚫 Este código ya fue UTILIZADO. Espera el siguiente ciclo de 30s.", Toast.LENGTH_LONG).show();
                break;

            case EXPIRED:
                Toast.makeText(this, "⚠️ El código ha EXPIRADO. Espera al nuevo código de 30s.", Toast.LENGTH_LONG).show();
                break;

            case NO_CODE:
                Toast.makeText(this, "Error de verificación TOTP.", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    // 🔑 AQUÍ MUESTRA LAS INSTRUCCIONES Y LA CLAVE SECRETA BASE32 DE GOOGLE AUTHENTICATOR
    private void showSecretHelpDialog() {
        String email = sessionManager.getLoggedEmail();
        String secretKey = sessionManager.getUserSecretKey(email);

        String message = "Cuenta: " + email + "\n\n" +
                "Clave Secreta TOTP (Base32):\n" + secretKey + "\n\n" +
                "Pasos para vincular:\n" +
                "1. Abre Google Authenticator.\n" +
                "2. Presiona '+' y selecciona 'Ingresar clave de configuración'.\n" +
                "3. Escribe 'UVM Seguro' y pega esta clave secreta.";

        new AlertDialog.Builder(this)
                .setTitle("🔑 Vincular Google Authenticator")
                .setMessage(message)
                .setPositiveButton("Copiar Clave", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = ClipData.newPlainText("TOTP Secret", secretKey);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(this, "Clave secreta copiada", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cerrar", null)
                .show();
    }

    private void redirectToLogin() {
        stopTimer();
        Intent intent = new Intent(TwoFactorActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void stopTimer() {
        if (timerHandler != null && timerRunnable != null) {
            timerHandler.removeCallbacks(timerRunnable);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
    }
}
