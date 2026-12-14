package com.miempresa.uvmseguro;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private ReportStorage reportStorage;
    private BottomNavigationView bottomNav;
    private int selectedCategoryIndexToPreselect = -1;
    private boolean isPhotoAttached = false;

    // Categorías y Subcategorías requeridas
    private final String[] CATEGORIES = {
            "💻 Problemas digitales",
            "👨‍🏫 Reportes sobre docentes",
            "🏢 Reportes administrativos",
            "🔍 Objetos perdidos",
            "🏫 Instalaciones universitarias"
    };

    private final String[][] SUBCATEGORIES = {
            // 0: Problemas digitales
            {
                    "No puedo ingresar a Blackboard",
                    "Problemas con mi correo institucional",
                    "Fallas en Conexión UVM",
                    "Acceso sospechoso a mi cuenta",
                    "Problemas con contraseñas"
            },
            // 1: Reportes sobre docentes
            {
                    "Problemas relacionados con las clases",
                    "Inconformidades con la atención del docente",
                    "Incumplimiento de horarios",
                    "Problemas de comunicación",
                    "Situaciones que el estudiante considere importante comunicar"
            },
            // 2: Reportes administrativos
            {
                    "Problemas con coordinadores",
                    "Mala atención administrativa",
                    "Problemas con trámites escolares",
                    "Inconvenientes con pagos o documentos",
                    "Dificultades con servicios estudiantiles"
            },
            // 3: Objetos perdidos
            {
                    "Reportar un objeto extraviado",
                    "Reportar un objeto encontrado"
            },
            // 4: Instalaciones universitarias
            {
                    "Mesas o sillas dañadas",
                    "Problemas con proyectores",
                    "Baños en mal estado",
                    "Fallas de iluminación",
                    "Problemas de limpieza"
            }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        reportStorage = new ReportStorage(this);

        // PROTECCIÓN DE RUTA INTERNA:
        // Bloqueo si no se ha superado el 2FA.
        if (checkProtectedAccess()) return;

        setContentView(R.layout.activity_main);

        FrameLayout hostFragment = findViewById(R.id.nav_host_fragment);
        bottomNav = findViewById(R.id.bottom_navigation);

        // Cargar vista inicial (Inicio)
        loadContent(R.id.nav_inicio, hostFragment);

        // Listener para la barra de navegación inferior
        bottomNav.setOnItemSelectedListener(item -> loadContent(item.getItemId(), hostFragment));
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkProtectedAccess();
    }

    // 🚫 AQUÍ ES LA PROTECCIÓN DE RUTA INTERNA (2FA): BLOQUEA Y EXPULSA SI NO TIENE SESIÓN FULLY_AUTHENTICATED
    private boolean checkProtectedAccess() {
        if (sessionManager.getSessionState() != SessionManager.SessionState.FULLY_AUTHENTICATED) {
            Toast.makeText(this, "🚫 Acceso Denegado (Protección 2FA): Se requiere autenticación completa.", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return true;
        }
        return false;
    }

    private boolean loadContent(int itemId, FrameLayout hostFragment) {
        hostFragment.removeAllViews();
        int layoutId;

        if (itemId == R.id.nav_inicio) {
            layoutId = R.layout.fragment_inicio;
        } else if (itemId == R.id.nav_documento) {
            layoutId = R.layout.fragment_documento;
        } else if (itemId == R.id.nav_herramientas) {
            layoutId = R.layout.fragment_herramientas;
        } else if (itemId == R.id.nav_alertas) {
            layoutId = R.layout.fragment_seguridad;
        } else if (itemId == R.id.nav_perfil) {
            layoutId = R.layout.fragment_perfil;
        } else {
            return false;
        }

        View inflatedView = getLayoutInflater().inflate(layoutId, hostFragment, true);

        // Configurar fragmento de Inicio (Categorías con clic directo)
        if (itemId == R.id.nav_inicio) {
            setupInicioFragment(inflatedView);
        }

        // Configurar fragmento de Reportes / Seguridad
        if (itemId == R.id.nav_alertas) {
            setupReportFragment(inflatedView);
        }

        // Configurar fragmento de Perfil
        if (itemId == R.id.nav_perfil) {
            setupPerfilFragment(inflatedView);
        }

        return true;
    }

    /**
     * Configura los accesos rápidos a las 5 categorías desde la pantalla de Inicio.
     */
    private void setupInicioFragment(View inflatedView) {
        View cardDigitales = inflatedView.findViewById(R.id.card_cat_digitales);
        View cardDocentes = inflatedView.findViewById(R.id.card_cat_docentes);
        View cardAdmin = inflatedView.findViewById(R.id.card_cat_administrativos);
        View cardObjetos = inflatedView.findViewById(R.id.card_cat_objetos);
        View cardInstalaciones = inflatedView.findViewById(R.id.card_cat_instalaciones);

        if (cardDigitales != null) {
            cardDigitales.setOnClickListener(v -> navigateToReportCategory(0));
        }
        if (cardDocentes != null) {
            cardDocentes.setOnClickListener(v -> navigateToReportCategory(1));
        }
        if (cardAdmin != null) {
            cardAdmin.setOnClickListener(v -> navigateToReportCategory(2));
        }
        if (cardObjetos != null) {
            cardObjetos.setOnClickListener(v -> navigateToReportCategory(3));
        }
        if (cardInstalaciones != null) {
            cardInstalaciones.setOnClickListener(v -> navigateToReportCategory(4));
        }
    }

    private void navigateToReportCategory(int categoryIndex) {
        selectedCategoryIndexToPreselect = categoryIndex;
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_alertas);
        }
    }

    /**
     * Configura el formulario interactivo para las 5 categorías de reportes e historial.
     */
    private void setupReportFragment(View inflatedView) {
        Spinner spCategoria = inflatedView.findViewById(R.id.sp_categoria);
        Spinner spSubcategoria = inflatedView.findViewById(R.id.sp_subcategoria);
        TextInputEditText etDetalles = inflatedView.findViewById(R.id.et_detalles_reporte);
        TextInputEditText etUbicacion = inflatedView.findViewById(R.id.et_ubicacion_reporte);
        MaterialButton btnAdjuntarFoto = inflatedView.findViewById(R.id.btn_adjuntar_foto);
        TextView tvFotoStatus = inflatedView.findViewById(R.id.tv_foto_status);
        MaterialButton btnEnviarReporte = inflatedView.findViewById(R.id.btn_enviar_reporte);

        isPhotoAttached = false;

        // Configurar Spinner de Categorías
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, CATEGORIES);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategoria.setAdapter(catAdapter);

        // Si venimos de un clic en el inicio, preseleccionamos la categoría escogida
        if (selectedCategoryIndexToPreselect >= 0 && selectedCategoryIndexToPreselect < CATEGORIES.length) {
            spCategoria.setSelection(selectedCategoryIndexToPreselect);
            selectedCategoryIndexToPreselect = -1; // Reset
        }

        // Evento al cambiar de categoría -> actualiza las subcategorías dinámicamente
        spCategoria.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String[] subCats = SUBCATEGORIES[position];
                ArrayAdapter<String> subAdapter = new ArrayAdapter<>(MainActivity.this, android.R.layout.simple_spinner_item, subCats);
                subAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                spSubcategoria.setAdapter(subAdapter);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Botón de adjuntar foto (Simulación interactiva de captura/galería)
        if (btnAdjuntarFoto != null && tvFotoStatus != null) {
            btnAdjuntarFoto.setOnClickListener(v -> {
                isPhotoAttached = !isPhotoAttached;
                if (isPhotoAttached) {
                    tvFotoStatus.setText("✓ Fotografía adjuntada: evidencia_reporte_uvm.jpg");
                    tvFotoStatus.setTextColor(Color.parseColor("#2E7D32"));
                    Toast.makeText(this, "Imagen cargada correctamente como evidencia", Toast.LENGTH_SHORT).show();
                } else {
                    tvFotoStatus.setText("Ninguna imagen seleccionada");
                    tvFotoStatus.setTextColor(Color.parseColor("#6B7280"));
                }
            });
        }

        // Botón Enviar Reporte
        if (btnEnviarReporte != null) {
            btnEnviarReporte.setOnClickListener(v -> {
                int catIndex = spCategoria.getSelectedItemPosition();
                String category = CATEGORIES[catIndex];
                String subcategory = spSubcategoria.getSelectedItem() != null ? spSubcategoria.getSelectedItem().toString() : "";
                String details = etDetalles.getText() != null ? etDetalles.getText().toString().trim() : "";
                String location = etUbicacion.getText() != null ? etUbicacion.getText().toString().trim() : "";
                String photoInfo = isPhotoAttached ? "evidencia_reporte_uvm.jpg" : "";

                if (details.isEmpty()) {
                    details = "Reporte registrado sobre: " + subcategory;
                }

                String email = sessionManager.getLoggedEmail();
                ReportItem created = reportStorage.createReport(category, subcategory, details, location, photoInfo, email);

                // Diálogo de confirmación
                new AlertDialog.Builder(this)
                        .setTitle("✅ Reporte Registrado Exitosamente")
                        .setMessage("Tu reporte ha sido enviado con el folio:\n\n" +
                                "Ticket: " + created.getTicketId() + "\n" +
                                "Categoría: " + category + "\n" +
                                "Subcategoría: " + subcategory + "\n" +
                                "Estado: En Revisión ⏳\n\n" +
                                "Recibirás actualizaciones en tu correo institucional.")
                        .setPositiveButton("Entendido", null)
                        .show();

                // Limpiar campos
                etDetalles.setText("");
                etUbicacion.setText("");
                isPhotoAttached = false;
                if (tvFotoStatus != null) {
                    tvFotoStatus.setText("Ninguna imagen seleccionada");
                    tvFotoStatus.setTextColor(Color.parseColor("#6B7280"));
                }

                // Actualizar historial visual en pantalla
                renderReportHistory(inflatedView);
            });
        }

        // Renderizar el historial de reportes guardados
        renderReportHistory(inflatedView);
    }

    /**
     * Dibuja dinámicamente las tarjetas de reportes previamente enviados en la pantalla.
     */
    private void renderReportHistory(View inflatedView) {
        LinearLayout llHistory = inflatedView.findViewById(R.id.ll_historial_reportes);
        TextView tvVacio = inflatedView.findViewById(R.id.tv_historial_vacio);

        if (llHistory == null) return;

        // Remover vistas anteriores excepto la etiqueta de vacío si la hay
        llHistory.removeAllViews();

        List<ReportItem> reports = reportStorage.getAllReports();

        if (reports.isEmpty()) {
            if (tvVacio != null) {
                tvVacio.setVisibility(View.VISIBLE);
                llHistory.addView(tvVacio);
            }
            return;
        }

        if (tvVacio != null) {
            tvVacio.setVisibility(View.GONE);
        }

        for (ReportItem item : reports) {
            CardView card = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(0, 0, 0, 24);
            card.setLayoutParams(cardParams);
            card.setRadius(24f);
            card.setCardElevation(6f);
            card.setCardBackgroundColor(Color.WHITE);

            LinearLayout container = new LinearLayout(this);
            container.setOrientation(LinearLayout.VERTICAL);
            container.setPadding(32, 28, 32, 28);

            // Ticket ID & Fecha
            TextView tvHeader = new TextView(this);
            tvHeader.setText(item.getTicketId() + "  •  " + item.getDate());
            tvHeader.setTextColor(Color.parseColor("#E53935"));
            tvHeader.setTextSize(12f);
            tvHeader.setTypeface(null, android.graphics.Typeface.BOLD);

            // Categoría y Subcategoría
            TextView tvTitle = new TextView(this);
            tvTitle.setText(item.getCategory() + "\n(" + item.getSubcategory() + ")");
            tvTitle.setTextColor(Color.parseColor("#111827"));
            tvTitle.setTextSize(15f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTitle.setPadding(0, 8, 0, 8);

            // Detalles
            TextView tvDetails = new TextView(this);
            tvDetails.setText("Detalles: " + item.getDetails());
            tvDetails.setTextColor(Color.parseColor("#374151"));
            tvDetails.setTextSize(13f);

            // Ubicación (si existe)
            TextView tvLocation = null;
            if (item.getLocation() != null && !item.getLocation().isEmpty()) {
                tvLocation = new TextView(this);
                tvLocation.setText("📍 Ubicación: " + item.getLocation());
                tvLocation.setTextColor(Color.parseColor("#1976D2"));
                tvLocation.setTextSize(12f);
                tvLocation.setPadding(0, 6, 0, 0);
            }

            // Evidencia fotográfica (si existe)
            TextView tvPhoto = null;
            if (item.getPhotoName() != null && !item.getPhotoName().isEmpty()) {
                tvPhoto = new TextView(this);
                tvPhoto.setText("📷 Foto adjunta: " + item.getPhotoName());
                tvPhoto.setTextColor(Color.parseColor("#2E7D32"));
                tvPhoto.setTextSize(12f);
                tvPhoto.setPadding(0, 4, 0, 0);
            }

            // Estado Badge
            TextView tvStatus = new TextView(this);
            tvStatus.setText("Estado: " + item.getStatus());
            tvStatus.setTextColor(Color.parseColor("#D81B60"));
            tvStatus.setTextSize(13f);
            tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
            tvStatus.setPadding(0, 10, 0, 0);

            container.addView(tvHeader);
            container.addView(tvTitle);
            container.addView(tvDetails);
            if (tvLocation != null) container.addView(tvLocation);
            if (tvPhoto != null) container.addView(tvPhoto);
            container.addView(tvStatus);

            card.addView(container);
            llHistory.addView(card);
        }
    }

    /**
     * Configura la vista de Perfil
     */
    private void setupPerfilFragment(View inflatedView) {
        TextView tvEmail = inflatedView.findViewById(R.id.tv_perfil_email);
        TextView tv2FAStatus = inflatedView.findViewById(R.id.tv_perfil_2fa_status);

        if (tvEmail != null) {
            tvEmail.setText("Usuario: " + sessionManager.getLoggedEmail());
        }

        if (tv2FAStatus != null) {
            tv2FAStatus.setText("Estado 2FA: VERIFICADO ✓ (Autenticación Completa)");
        }

        MaterialButton btnLogout = inflatedView.findViewById(R.id.btn_cerrar_sesion);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                sessionManager.logout();
                Toast.makeText(this, "Sesión cerrada correctamente", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }
    }
}
