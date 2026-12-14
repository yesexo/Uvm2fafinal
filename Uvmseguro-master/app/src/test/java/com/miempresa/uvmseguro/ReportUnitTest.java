package com.miempresa.uvmseguro;

import android.content.SharedPreferences;
import org.junit.Before;
import org.junit.Test;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.Assert.*;

/**
 * Pruebas unitarias para el módulo de Reportes de 5 Categorías en UVM Seguro.
 */
public class ReportUnitTest {

    private ReportStorage reportStorage;
    private FakeSharedPreferences fakePrefs;

    @Before
    public void setUp() {
        fakePrefs = new FakeSharedPreferences();
        reportStorage = new ReportStorage(fakePrefs);
    }

    @Test
    public void testCreateReportProblemasDigitales() {
        ReportItem item = reportStorage.createReport(
                "💻 Problemas digitales",
                "No puedo ingresar a Blackboard",
                "Error al ingresar la contraseña en el portal de Blackboard.",
                "Edificio A - Lab 1",
                "",
                "alumno@uvm.edu.mx"
        );

        assertNotNull(item);
        assertTrue(item.getTicketId().startsWith("UVM-"));
        assertEquals("💻 Problemas digitales", item.getCategory());
        assertEquals("No puedo ingresar a Blackboard", item.getSubcategory());
        assertEquals("En Revisión ⏳", item.getStatus());

        List<ReportItem> reports = reportStorage.getAllReports();
        assertEquals(1, reports.size());
        assertEquals(item.getTicketId(), reports.get(0).getTicketId());
    }

    @Test
    public void testCreateReportObjetosPerdidosConFoto() {
        ReportItem item = reportStorage.createReport(
                "🔍 Objetos perdidos",
                "Reportar un objeto extraviado",
                "Mochila azul marca Nike con credencial dentro.",
                "Biblioteca Piso 2",
                "evidencia_reporte_uvm.jpg",
                "alumno@uvm.edu.mx"
        );

        assertNotNull(item);
        assertEquals("🔍 Objetos perdidos", item.getCategory());
        assertEquals("evidencia_reporte_uvm.jpg", item.getPhotoName());
        assertEquals("Biblioteca Piso 2", item.getLocation());

        List<ReportItem> reports = reportStorage.getAllReports();
        assertEquals(1, reports.size());
        assertEquals("evidencia_reporte_uvm.jpg", reports.get(0).getPhotoName());
    }

    @Test
    public void testCreateReportInstalacionesUniversitarias() {
        ReportItem item = reportStorage.createReport(
                "🏫 Instalaciones universitarias",
                "Mesas o sillas dañadas",
                "Silla con pata rota en el aula 204.",
                "Edificio B, Aula 204",
                "",
                "alumno@uvm.edu.mx"
        );

        assertNotNull(item);
        assertEquals("🏫 Instalaciones universitarias", item.getCategory());
        assertEquals("Mesas o sillas dañadas", item.getSubcategory());
    }

    // FakeSharedPreferences para pruebas aisladas JVM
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
