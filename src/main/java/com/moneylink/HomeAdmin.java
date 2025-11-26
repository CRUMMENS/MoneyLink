package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

import com.moneylink.AppState.AppState;

public class HomeAdmin extends JFrame {

    private String token;
    private int userId;
    private JLabel alertBadge; // Etiqueta para el indicador visual (!)
    private final String ALERTS_FILE;

    // --- Colores Corporativos ---
    private final Color CORPORATE_CYAN = new Color(0, 204, 204);
    private final Color ALERT_RED = new Color(220, 0, 0);

    public HomeAdmin() {
        AppState appState = AppState.getInstance();
        this.token = appState.getToken();
        this.userId = Integer.parseInt(appState.getUserId());
        this.ALERTS_FILE = "alerts_" + userId + ".json"; // Archivo de alertas local
        initUI();
        // Cargar estado de las alertas/invitaciones al iniciar
        checkForAlerts(); 
    }

    private void initUI() {
        setTitle("MoneyLink - Panel Admin");
        setSize(500, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(CORPORATE_CYAN);

        // --- SALUDO ---
        JLabel welcomeLabel = new JLabel("Saludos, Admin", SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 25));
        welcomeLabel.setForeground(new Color(228, 228, 106));
        welcomeLabel.setBounds(50, 30, 400, 40);
        add(welcomeLabel);

        // --------------------------------- //
        //         BOTONES IZQUIERDA 
        // --------------------------------- //
        
        // --- BOTON FINANZAS ---
        JButton financesButton = new JButton("Finanzas");
        financesButton.setBounds(70, 100, 150, 35);
        styleButton(financesButton);
        financesButton.addActionListener(e -> new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                new Finances(token).setVisible(true);
                return null;
            }
        }.execute());
        add(financesButton);

        // --- BOTON SALAS ---
        JButton roomsButton = new JButton("Salas");
        roomsButton.setBounds(70, 160, 150, 35);
        styleButton(roomsButton);
        roomsButton.addActionListener(e -> new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                new UserRooms(token).setVisible(true);
                return null;
            }
        }.execute());
        add(roomsButton);

        // --- BOTON MIEMBROS ---
        JButton membersButton = new JButton("Miembros");
        membersButton.setBounds(70, 220, 150, 35);
        styleButton(membersButton);
        membersButton.addActionListener(e -> new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                new Members(token).setVisible(true);
                return null;
            }
        }.execute());
        add(membersButton);

        // --- BOTON LISTA USUARIOS ---
        JButton usersButton = new JButton("Lista Usuarios");
        usersButton.setBounds(70, 280, 150, 35);
        styleButton(usersButton);
        usersButton.addActionListener(e -> new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                new UserList(token, userId).setVisible(true); 
                return null;
            }
        }.execute());
        add(usersButton);

        // --------------------------------- //
        //         BOTONES DERECHA 
        // --------------------------------- //
        
        // --- BOTON ESTADISTICAS ---
        JButton statisticsButton = new JButton("Estadísticas");
        statisticsButton.setBounds(250, 100, 150, 35);
        styleButton(statisticsButton);
        statisticsButton.addActionListener(e -> new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                new Statistics(token).setVisible(true);
                return null;
            }
        }.execute());
        add(statisticsButton);

        // --- BOTON OBJETIVOS ---
        JButton goalsButton = new JButton("Objetivos");
        goalsButton.setBounds(250, 160, 150, 35);
        styleButton(goalsButton);
        goalsButton.addActionListener(e -> new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                new Goals(token).setVisible(true);
                return null;
            }
        }.execute());
        add(goalsButton);

        // --- BOTON MI CUENTA ---
        JButton accountButton = new JButton("Mi cuenta");
        accountButton.setBounds(250, 220, 150, 35);
        styleButton(accountButton);
        accountButton.addActionListener(e -> {
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    new MyAccount(token, userId).setVisible(true);  
                    return null;
                }
                @Override
                protected void done() {
                    checkForAlerts(); // Revisa si sigue habiendo alertas/invitaciones al cerrar MyAccount
                }
            }.execute();
        });
        add(accountButton);
        
        // --- INDICADOR DE ALERTA (!) ---
        alertBadge = new JLabel("!", SwingConstants.CENTER);
        alertBadge.setBounds(415, 225, 25, 25); 
        alertBadge.setForeground(Color.WHITE);
        alertBadge.setBackground(ALERT_RED);
        alertBadge.setOpaque(true);
        alertBadge.setFont(new Font("Segoe UI", Font.BOLD, 14));
        alertBadge.setBorder(BorderFactory.createLineBorder(Color.BLACK, 1));
        alertBadge.setVisible(false); // Inicialmente oculto
        add(alertBadge);


        // --- BOTÓN LOGOUT ---
        JButton logoutButton = new JButton("Cerrar sesión");
        logoutButton.setBounds(170, 350, 150, 35);
        logoutButton.setBackground(new Color(255, 204, 204));
        logoutButton.setFocusPainted(false);
        logoutButton.addActionListener(e -> {
            int option = JOptionPane.showConfirmDialog(this,
                    "¿Seguro que deseas cerrar sesión?",
                    "Confirmar logout",
                    JOptionPane.YES_NO_OPTION);
            if (option == JOptionPane.YES_OPTION) {
                dispose();
                new Index().setVisible(true);
            }
        });
        add(logoutButton);
    }

    // --- ESTILO DE BOTONES CON HOVER ---
    private void styleButton(JButton button) {
        button.setBackground(new Color(204, 255, 255));
        button.setFocusPainted(false);
        Color normal = button.getBackground();
        Color hover = normal.brighter();
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { button.setBackground(hover); }
            @Override public void mouseExited(MouseEvent e) { button.setBackground(normal); }
        });
    }


    // LÓGICA DE ALERTA : Revisa si hay invitaciones pendientes o alertas de gasto superadas.
    private void checkForAlerts() {
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                try {
                    // 1. Verificar invitaciones pendientes
                    boolean hasPendingInvitations = checkPendingInvitations();
                    if (hasPendingInvitations) return true; // Si ya hay invitaciones, mostrar alerta

                    // 2. Verificar alertas de gasto > 80%
                    return checkSpendingAlerts();
                    
                } catch (Exception e) {
                    System.err.println("Error al verificar alertas: " + e.getMessage());
                    return false; 
                }
            }

            @Override
            protected void done() {
                try {
                    boolean showBadge = get();
                    alertBadge.setVisible(showBadge);
                } catch (Exception ignored) { /* Manejado en doInBackground */ }
            }
        }.execute();
    }

    /**
     * Consulta la API para ver si hay invitaciones recibidas pendientes.
     */
    private boolean checkPendingInvitations() {
        try {
            URL url = new URL("https://ioc.ferter.es/api/invitaciones/recibidas");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestMethod("GET");

            if (conn.getResponseCode() == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();
                
                JSONObject json = new JSONObject(response.toString());
                if ("1".equals(json.optString("status"))) {
                    JSONArray invitations = json.optJSONArray("invitaciones");
                    return invitations != null && invitations.length() > 0;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
    
    /**
     * Verifica si alguna alerta local supera el 80% del límite consultando la API.
     */
    private boolean checkSpendingAlerts() {
        List<SpendLimitAlert> alerts = loadLocalAlerts();
        if (alerts.isEmpty()) return false;

        for (SpendLimitAlert alert : alerts) {
            try {
                double currentSpend = fetchCurrentSpendingSync(alert.salaId);
                double percentage = (currentSpend / alert.limit) * 100;
                if (percentage > 80.0) {
                    return true; // ¡Alerta encontrada!
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    // Helper para obtener gasto actual (Síncrono)
    private double fetchCurrentSpendingSync(int salaId) throws Exception {
        URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId + "/0");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestProperty("Authorization", "Bearer " + token);
        conn.setRequestMethod("GET");
        
        if (conn.getResponseCode() != 200) return 0;
        
        BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String l; while((l=in.readLine())!=null) sb.append(l);
        JSONObject json = new JSONObject(sb.toString());
        if(json.has("sala")) {
            return json.getJSONObject("sala").optDouble("gastos", 0);
        }
        return 0;
    }

    // Helper para cargar alertas locales
    private List<SpendLimitAlert> loadLocalAlerts() {
        List<SpendLimitAlert> alerts = new ArrayList<>();
        File f = new File(ALERTS_FILE);
        if(!f.exists()) return alerts;
        
        try (BufferedReader reader = new BufferedReader(new FileReader(f))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while((line = reader.readLine()) != null) sb.append(line);
            JSONArray arr = new JSONArray(sb.toString());
            for(int i=0; i<arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                alerts.add(new SpendLimitAlert(obj.getInt("id"), obj.getString("name"), obj.getDouble("limit")));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return alerts;
    }

    // Clase auxiliar interna para alertas
    private static class SpendLimitAlert {
        int salaId; String salaName; double limit;
        public SpendLimitAlert(int id, String name, double l) { this.salaId = id; this.salaName = name; this.limit = l; }
    }
}