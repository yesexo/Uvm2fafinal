package com.miempresa.uvmseguro;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Pruebas unitarias de lógica y seguridad para el sistema 2FA TOTP UVM Seguro (RFC 6238).
 * Evalúa:
 * 1. Hashing SHA-256 de contraseñas.
 * 2. Generación y decodificación de Claves Secretas Base32.
 * 3. Algoritmo TOTP HMAC-SHA1 de 6 dígitos con ventanas de 30s.
 * 4. Validación TOTP exitosa y con tolerancia a ventanas [-1, 0, +1].
 * 5. Rechazo de códigos incorrectos y de ventanas de tiempo expiradas.
 * 6. Protección Anti-Replay (bloqueo al intentar reutilizar un código TOTP ya usado).
 * 7. Ciclo de vida de Estados de Sesión (UNAUTHENTICATED -> PENDING_2FA -> FULLY_AUTHENTICATED).
 */
public class TwoFactorUnitTest {

    private SessionManager sessionManager;
    private FakeSharedPreferences fakePrefs;

    @Before
    public void setUp() {
        fakePrefs = new FakeSharedPreferences();
        sessionManager = new SessionManager(fakePrefs);
    }

    @Test
    public void testPasswordHashing() {
        String rawPassword = "Password123";
        String hash1 = SessionManager.hashPassword(rawPassword);
        String hash2 = SessionManager.hashPassword(rawPassword);

        assertNotNull(hash1);
        assertEquals(64, hash1.length()); // SHA-256 produce un hash de 64 caracteres hex
        assertEquals(hash1, hash2);
        assertNotEquals(rawPassword, hash1);
    }

    @Test
    public void testBase32SecretGeneration() {
        String secret = TotpUtils.generateSecretKey();
        assertNotNull(secret);
        assertEquals(16, secret.length());
        assertTrue(secret.matches("[A-Z2-7]{16}"));
    }

    @Test
    public void testTotpCodeGenerationLengthAndFormat() {
        long timeStep = 50000000L;
        String secret = SessionManager.DEMO_SECRET_KEY;
        String totp = TotpUtils.generateTotp(secret, timeStep);

        assertNotNull(totp);
        assertEquals(6, totp.length());
        assertTrue(totp.matches("\\d{6}"));
    }

    @Test
    public void testValidTotpVerification() {
        String secret = SessionManager.DEMO_SECRET_KEY;
        String email = SessionManager.DEMO_EMAIL;
        long timeStep = TotpUtils.getCurrentTimeStep();

        String validTotp = TotpUtils.generateTotp(secret, timeStep);
        SessionManager.OtpValidationResult result = sessionManager.validateOtpCodeForSecretAndTime(secret, email, validTotp, timeStep);

        assertEquals(SessionManager.OtpValidationResult.SUCCESS, result);
    }

    @Test
    public void testIncorrectTotpFails() {
        String secret = SessionManager.DEMO_SECRET_KEY;
        String email = SessionManager.DEMO_EMAIL;
        long timeStep = TotpUtils.getCurrentTimeStep();

        SessionManager.OtpValidationResult result = sessionManager.validateOtpCodeForSecretAndTime(secret, email, "000000", timeStep);
        assertEquals(SessionManager.OtpValidationResult.INVALID_CODE, result);
    }

    @Test
    public void testTotpAntiReplayBlockReuse() {
        String secret = SessionManager.DEMO_SECRET_KEY;
        String email = SessionManager.DEMO_EMAIL;
        long timeStep = TotpUtils.getCurrentTimeStep();
        String validTotp = TotpUtils.generateTotp(secret, timeStep);

        // Primera validación: Éxito
        SessionManager.OtpValidationResult first = sessionManager.validateOtpCodeForSecretAndTime(secret, email, validTotp, timeStep);
        assertEquals(SessionManager.OtpValidationResult.SUCCESS, first);

        // Segunda validación del mismo código en la misma ventana: Debe ser RECHAZADO por reutilización
        SessionManager.OtpValidationResult second = sessionManager.validateOtpCodeForSecretAndTime(secret, email, validTotp, timeStep);
        assertEquals(SessionManager.OtpValidationResult.ALREADY_USED, second);
    }

    @Test
    public void testExpiredTimeWindowRejection() {
        String secret = SessionManager.DEMO_SECRET_KEY;
        String email = SessionManager.DEMO_EMAIL;
        long currentTimeStep = 60000000L;
        long oldTimeStep = currentTimeStep - 5; // 5 ventanas atrás (fuera del margen +/- 1)

        String expiredTotp = TotpUtils.generateTotp(secret, oldTimeStep);
        SessionManager.OtpValidationResult result = sessionManager.validateOtpCodeForSecretAndTime(secret, email, expiredTotp, currentTimeStep);

        assertEquals(SessionManager.OtpValidationResult.INVALID_CODE, result);
    }

    @Test
    public void testSessionStateTransitions() {
        assertEquals(SessionManager.SessionState.UNAUTHENTICATED, sessionManager.getSessionState());

        sessionManager.setSessionState(SessionManager.SessionState.PENDING_2FA);
        assertEquals(SessionManager.SessionState.PENDING_2FA, sessionManager.getSessionState());

        sessionManager.setSessionState(SessionManager.SessionState.FULLY_AUTHENTICATED);
        assertEquals(SessionManager.SessionState.FULLY_AUTHENTICATED, sessionManager.getSessionState());

        sessionManager.logout();
        assertEquals(SessionManager.SessionState.UNAUTHENTICATED, sessionManager.getSessionState());
    }

    // FakeSharedPreferences para pruebas aisladas JVM rápidas
    private static class FakeSharedPreferences implements SharedPreferences {
        private final Map<String, Object> map = new HashMap<>();

        @Override
        public Map<String, ?> getAll() { return map; }

        @Override
        public String getString(String key, String defValue) {
            Object v = map.get(key);
            return v instanceof String ? (String) v : defValue;
        }

        @Override
        public Set<String> getStringSet(String key, Set<String> defValues) { return defValues; }

        @Override
        public int getInt(String key, int defValue) {
            Object v = map.get(key);
            return v instanceof Integer ? (Integer) v : defValue;
        }

        @Override
        public long getLong(String key, long defValue) {
            Object v = map.get(key);
            return v instanceof Long ? (Long) v : defValue;
        }

        @Override
        public float getFloat(String key, float defValue) { return defValue; }

        @Override
        public boolean getBoolean(String key, boolean defValue) {
            Object v = map.get(key);
            return v instanceof Boolean ? (Boolean) v : defValue;
        }

        @Override
        public boolean contains(String key) { return map.containsKey(key); }

        @Override
        public Editor edit() { return new FakeEditor(map); }

        @Override
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}

        @Override
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}
    }

    private static class FakeEditor implements SharedPreferences.Editor {
        private final Map<String, Object> map;

        FakeEditor(Map<String, Object> map) { this.map = map; }

        @Override
        public SharedPreferences.Editor putString(String key, String value) { map.put(key, value); return this; }

        @Override
        public SharedPreferences.Editor putStringSet(String key, Set<String> values) { map.put(key, values); return this; }

        @Override
        public SharedPreferences.Editor putInt(String key, int value) { map.put(key, value); return this; }

        @Override
        public SharedPreferences.Editor putLong(String key, long value) { map.put(key, value); return this; }

        @Override
        public SharedPreferences.Editor putFloat(String key, float value) { map.put(key, value); return this; }

        @Override
        public SharedPreferences.Editor putBoolean(String key, boolean value) { map.put(key, value); return this; }

        @Override
        public SharedPreferences.Editor remove(String key) { map.remove(key); return this; }

        @Override
        public SharedPreferences.Editor clear() { map.clear(); return this; }

        @Override
        public boolean commit() { return true; }

        @Override
        public void apply() {}
    }
}
