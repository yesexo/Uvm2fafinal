package com.miempresa.uvmseguro;

import android.content.Context;
import android.content.SharedPreferences;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

public class SessionManager {

    private static final String PREF_NAME = "UvmSeguroSession";
    private static final String KEY_SESSION_STATE = "session_state";
    private static final String KEY_LOGGED_EMAIL = "logged_email";

    public static final String DEMO_EMAIL = "alumno@uvm.edu.mx";
    public static final String DEMO_SECRET_KEY = "JBSWY3DPEHPK3PXP";

    // 🔒 ESTADOS DE LA SESIÓN 2FA
    public enum SessionState {
        UNAUTHENTICATED,    // Sin autenticar
        PENDING_2FA,        // Pasó el 1er factor, pendiente de 2FA
        FULLY_AUTHENTICATED // 2FA superado con éxito
    }

    public enum OtpValidationResult {
        SUCCESS,
        INVALID_CODE,
        EXPIRED,
        ALREADY_USED,
        NO_CODE
    }

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        ensureDefaultUser();
    }

    public SessionManager(SharedPreferences prefs) {
        this.prefs = prefs;
        ensureDefaultUser();
    }

    private void ensureDefaultUser() {
        if (!prefs.contains("user_" + DEMO_EMAIL)) {
            registerUser(DEMO_EMAIL, "123456", DEMO_SECRET_KEY);
        }
    }

    public boolean registerUser(String email, String rawPassword) {
        return registerUser(email, rawPassword, TotpUtils.generateSecretKey());
    }

    // 🔑 AQUÍ SE ALMACENA LA CLAVE SECRETA BASE32 Y EL HASH SHA-256 DE LA CONTRASEÑA
    public boolean registerUser(String email, String rawPassword, String secretKey) {
        if (email == null || email.trim().isEmpty() || rawPassword == null || rawPassword.trim().isEmpty()) {
            return false;
        }
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        String hashedPassword = hashPassword(rawPassword);
        String finalSecret = (secretKey != null && !secretKey.trim().isEmpty()) ? secretKey.trim() : TotpUtils.generateSecretKey();

        prefs.edit()
                .putString("user_" + cleanEmail, hashedPassword)
                .putString("secret_" + cleanEmail, finalSecret)
                .apply();
        return true;
    }

    // 🔑 AQUÍ SE RECUPERA LA CLAVE SECRETA BASE32 ASIGNADA AL USUARIO
    public String getUserSecretKey(String email) {
        if (email == null) return DEMO_SECRET_KEY;
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        return prefs.getString("secret_" + cleanEmail, DEMO_SECRET_KEY);
    }

    // 🔒 AQUÍ SE COMPARA EL HASH SHA-256 DEL PRIMER FACTOR
    public boolean validateCredentials(String email, String rawPassword) {
        if (email == null || rawPassword == null) return false;
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        String storedHash = prefs.getString("user_" + cleanEmail, null);
        if (storedHash == null) return false;

        String inputHash = hashPassword(rawPassword);
        return storedHash.equals(inputHash);
    }

    public SessionState getSessionState() {
        String stateStr = prefs.getString(KEY_SESSION_STATE, SessionState.UNAUTHENTICATED.name());
        try {
            return SessionState.valueOf(stateStr);
        } catch (Exception e) {
            return SessionState.UNAUTHENTICATED;
        }
    }

    public void setSessionState(SessionState state) {
        prefs.edit().putString(KEY_SESSION_STATE, state.name()).apply();
    }

    public void setLoggedEmail(String email) {
        prefs.edit().putString(KEY_LOGGED_EMAIL, email != null ? email.trim().toLowerCase(Locale.ROOT) : "").apply();
    }

    public String getLoggedEmail() {
        return prefs.getString(KEY_LOGGED_EMAIL, DEMO_EMAIL);
    }

    public OtpValidationResult validateOtpCode(String inputCode) {
        String email = getLoggedEmail();
        String secretKey = getUserSecretKey(email);
        return validateOtpCodeForSecretAndTime(secretKey, email, inputCode, TotpUtils.getCurrentTimeStep());
    }

    // 🔑 AQUÍ SE EJECUTA LA VALIDACIÓN DEL 2FA (TOTP RFC 6238)
    public OtpValidationResult validateOtpCodeForSecretAndTime(String secretKey, String email, String inputCode, long currentTimeStep) {
        if (inputCode == null || inputCode.trim().length() != 6) {
            return OtpValidationResult.INVALID_CODE;
        }

        String cleanCode = inputCode.trim();
        String cleanEmail = email != null ? email.trim().toLowerCase(Locale.ROOT) : DEMO_EMAIL;

        // ⏱️ AQUÍ SE REVISA LA TOLERANCIA DE VENTANAS DE TIEMPO [-1, 0, +1] (MARGEN DE DESFASE DEL RELOJ)
        long matchedTimeStep = -1L;
        for (int i = -1; i <= 1; i++) {
            long testStep = currentTimeStep + i;
            String expectedTotp = TotpUtils.generateTotp(secretKey, testStep);
            if (cleanCode.equals(expectedTotp)) {
                matchedTimeStep = testStep;
                break;
            }
        }

        if (matchedTimeStep == -1L) {
            return OtpValidationResult.INVALID_CODE;
        }

        // 🛡️ AQUÍ ES LA PROTECCIÓN ANTI-REPLAY (IMPIDE VOLVER A USAR UN CÓDIGO TOTP YA USADO)
        long lastUsedTimeStep = prefs.getLong("last_timestep_" + cleanEmail, -1L);
        if (matchedTimeStep <= lastUsedTimeStep) {
            return OtpValidationResult.ALREADY_USED;
        }

        prefs.edit().putLong("last_timestep_" + cleanEmail, matchedTimeStep).apply();
        return OtpValidationResult.SUCCESS;
    }

    public void logout() {
        prefs.edit()
                .putString(KEY_SESSION_STATE, SessionState.UNAUTHENTICATED.name())
                .remove(KEY_LOGGED_EMAIL)
                .apply();
    }

    // 🔒 AQUÍ SE GENERA EL HASH SHA-256 DE LA CONTRASEÑA
    public static String hashPassword(String password) {
        if (password == null) return "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return password;
        }
    }
}
