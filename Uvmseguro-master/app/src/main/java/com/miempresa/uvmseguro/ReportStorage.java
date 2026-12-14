package com.miempresa.uvmseguro;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Almacenamiento local para los reportes de las 5 categorías de UVM Seguro.
 * Permite guardar, recuperar y consultar los reportes estudiantiles.
 */
public class ReportStorage {

    private static final String PREF_REPORTS = "UvmSeguroReports";
    private static final String KEY_REPORTS_LIST = "reports_json_list";
    private final SharedPreferences prefs;

    public ReportStorage(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_REPORTS, Context.MODE_PRIVATE);
    }

    public ReportStorage(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    /**
     * Guarda un nuevo reporte con ID de Ticket único y timestamp actual.
     */
    public ReportItem createReport(String category, String subcategory, String details,
                                  String location, String photoName, String userEmail) {
        String ticketId = "UVM-" + (1000 + new Random().nextInt(9000));
        String date = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date());
        String status = "En Revisión ⏳";

        ReportItem report = new ReportItem(ticketId, category, subcategory, details, location, photoName, date, status, userEmail);

        List<ReportItem> list = getAllReports();
        list.add(0, report); // Agregar al inicio (más reciente primero)

        saveReportsList(list);
        return report;
    }

    /**
     * Obtiene la lista de todos los reportes guardados.
     */
    public List<ReportItem> getAllReports() {
        List<ReportItem> list = new ArrayList<>();
        String jsonStr = prefs.getString(KEY_REPORTS_LIST, null);
        if (jsonStr == null || jsonStr.isEmpty()) {
            return list;
        }

        try {
            JSONArray array = new JSONArray(jsonStr);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                ReportItem item = new ReportItem(
                        obj.optString("ticketId", "UVM-0000"),
                        obj.optString("category", "General"),
                        obj.optString("subcategory", "General"),
                        obj.optString("details", ""),
                        obj.optString("location", ""),
                        obj.optString("photoName", ""),
                        obj.optString("date", ""),
                        obj.optString("status", "En Revisión ⏳"),
                        obj.optString("userEmail", "")
                );
                list.add(item);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    private void saveReportsList(List<ReportItem> list) {
        JSONArray array = new JSONArray();
        for (ReportItem item : list) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("ticketId", item.getTicketId());
                obj.put("category", item.getCategory());
                obj.put("subcategory", item.getSubcategory());
                obj.put("details", item.getDetails());
                obj.put("location", item.getLocation());
                obj.put("photoName", item.getPhotoName());
                obj.put("date", item.getDate());
                obj.put("status", item.getStatus());
                obj.put("userEmail", item.getUserEmail());
                array.put(obj);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        prefs.edit().putString(KEY_REPORTS_LIST, array.toString()).apply();
    }
}
