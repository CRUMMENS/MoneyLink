package com.moneylink;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.*;

public class MyAccount extends JFrame {

    private String token;
    private int userId;
    
    // Modelos y Tablas
    private DefaultTableModel receivedModel, sentModel, alertsModel;
    private JTable receivedTable, sentTable, alertsTable;
    
    // Datos para Alertas
    private JSONArray availableSalas;
    private Map<String, Integer> salaMap = new HashMap<>();
    private List<SpendLimitAlert> activeAlerts = new ArrayList<>();
    private final String ALERTS_FILE;

    // Colores Corporativos
    private final Color BG_COLOR = new Color(0, 204, 204);
    private final Color TITLE_YELLOW = new Color(228, 228, 106);
    private final Color BTN_BLUE = new Color(204, 229, 255);
    private final Color BTN_RED = new Color(255, 204, 204);
    private final Color TEXT_DARK = new Color(50, 50, 50);
    private final Color ALERT_TEXT_RED = new Color(220, 0, 0); 

    public MyAccount(String token, int userId) {
        this.token = token;
        this.userId = userId;
        this.ALERTS_FILE = "alerts_" + userId + ".json"; 

        setTitle("Mi cuenta");
        setSize(600, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(BG_COLOR);
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        JScrollPane frameScroll = new JScrollPane(mainPanel);
        frameScroll.setBorder(null);
        frameScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        frameScroll.getVerticalScrollBar().setUnitIncrement(16);
        setContentPane(frameScroll);

        // --- 1. TÍTULO ---
        JLabel titleLabel = new JLabel("Mi cuenta", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 32));
        titleLabel.setForeground(TITLE_YELLOW);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(20));

        // --- 2. INFO USUARIO ---
        addUserInfoSection(mainPanel);
        mainPanel.add(Box.createVerticalStrut(30));

        // --- 3. ALERTAS DE GASTO ---
        addAlertsSection(mainPanel);
        mainPanel.add(Box.createVerticalStrut(30));

        // --- 4. INVITACIONES PENDIENTES ---
        addSectionLabel(mainPanel, "Invitaciones pendientes");
        
        receivedModel = new DefaultTableModel(new Object[]{"Sala", "Anfitrión", "Acciones"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return column == 2; }
        };
        receivedTable = setupTable(receivedModel);
        receivedTable.getColumn("Acciones").setCellRenderer(new ReceivedButtonRenderer());
        receivedTable.getColumn("Acciones").setCellEditor(new ReceivedButtonEditor(new JCheckBox()));
        
        receivedTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        receivedTable.getColumnModel().getColumn(1).setPreferredWidth(150);
        receivedTable.getColumnModel().getColumn(2).setPreferredWidth(220);

        JScrollPane scrollReceived = new JScrollPane(receivedTable);
        styleScrollPane(scrollReceived);
        mainPanel.add(scrollReceived);
        mainPanel.add(Box.createVerticalStrut(30));

        // --- 5. INVITACIONES ENVIADAS ---
        addSectionLabel(mainPanel, "Invitaciones enviadas");
        
        sentModel = new DefaultTableModel(new Object[]{"Sala", "Invitado", "Acciones"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return column == 2; }
        };
        sentTable = setupTable(sentModel);
        sentTable.getColumn("Acciones").setCellRenderer(new SentButtonRenderer());
        sentTable.getColumn("Acciones").setCellEditor(new SentButtonEditor(new JCheckBox()));
        
        sentTable.getColumnModel().getColumn(0).setPreferredWidth(180);
        sentTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        sentTable.getColumnModel().getColumn(2).setPreferredWidth(160);

        JScrollPane scrollSent = new JScrollPane(sentTable);
        styleScrollPane(scrollSent);
        mainPanel.add(scrollSent);
        mainPanel.add(Box.createVerticalStrut(20));

        // --- 6. BOTÓN ATRÁS ---
        JButton backButton = new JButton("Atrás");
        backButton.setBackground(BTN_RED);
        backButton.setFocusPainted(false);
        backButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        backButton.setMaximumSize(new Dimension(120, 35));
        backButton.addActionListener(e -> dispose());
        mainPanel.add(backButton);

        // --- CARGA DE DATOS ---
        SwingUtilities.invokeLater(() -> {
            loadLocalAlerts(); 
            loadReceivedInvitations();
            loadSentInvitations();
            loadSalasAndAlerts(); 
        });
    }
    
    // --- Helpers de Diseño ---
    private void addSectionLabel(JPanel p, String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, 18));
        l.setForeground(Color.BLACK);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(10));
    }

    private JTable setupTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(40);
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        return t;
    }

    private void styleScrollPane(JScrollPane scroll) {
        scroll.setPreferredSize(new Dimension(520, 140));
        scroll.setMaximumSize(new Dimension(520, 140));
        scroll.setAlignmentX(Component.CENTER_ALIGNMENT);
        scroll.setBorder(BorderFactory.createLineBorder(Color.GRAY, 1));
    }

    // ==========================================================================
    // SECCIÓN: INFORMACIÓN DE USUARIO
    // ==========================================================================
    private void addUserInfoSection(JPanel mainPanel) {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBackground(BG_COLOR);
        container.setAlignmentX(Component.CENTER_ALIGNMENT);
        container.setMaximumSize(new Dimension(520, 160));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBackground(Color.WHITE);
        infoPanel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.GRAY, 1),
            new EmptyBorder(15, 15, 15, 15)
        ));
        
        JLabel nameLabel = new JLabel("Usuario: Cargando...");
        JLabel emailLabel = new JLabel("Email: Cargando...");
        
        Font f = new Font("Segoe UI", Font.PLAIN, 14);
        nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        emailLabel.setFont(f);
        
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        emailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton editBtn = new JButton("Editar datos");
        editBtn.setBackground(BTN_BLUE);
        editBtn.setFocusPainted(false);
        editBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        editBtn.addActionListener(e -> openEditUserDialog(nameLabel.getText().replace("Usuario: ", "")));

        infoPanel.add(nameLabel);
        infoPanel.add(Box.createVerticalStrut(5));
        infoPanel.add(emailLabel);
        infoPanel.add(Box.createVerticalStrut(15));
        infoPanel.add(editBtn);
        
        container.add(infoPanel);
        mainPanel.add(container);

        new Thread(() -> {
            try {
                URL url = new URL("https://ioc.ferter.es/api/users/" + userId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                
                if (conn.getResponseCode() == 200) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) sb.append(line);
                    JSONObject json = new JSONObject(sb.toString());
                    
                    if (json.optInt("status") == 1) {
                        JSONObject u = json.getJSONObject("user");
                        SwingUtilities.invokeLater(() -> {
                            nameLabel.setText("Usuario: " + u.optString("name"));
                            emailLabel.setText("Email: " + u.optString("email"));
                        });
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void openEditUserDialog(String currentName) {
        JDialog d = new JDialog(this, "Editar Datos Personales", true);
        d.setSize(400, 250);
        d.setLocationRelativeTo(this);
        d.setLayout(new BorderLayout());
        
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(new EmptyBorder(20, 30, 10, 30));
        contentPanel.setBackground(BG_COLOR);

        JTextField nameField = new JTextField(currentName);
        nameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        
        JPasswordField passField = new JPasswordField();
        passField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        
        JLabel lName = new JLabel("Nuevo Nombre:");
        lName.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lPass = new JLabel("Nueva Contraseña:");
        lPass.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        contentPanel.add(lName);
        contentPanel.add(nameField);
        contentPanel.add(Box.createVerticalStrut(15));
        contentPanel.add(lPass);
        contentPanel.add(passField);
        
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnPanel.setBackground(BG_COLOR);
        
        JButton save = new JButton("Guardar");
        save.setBackground(BTN_BLUE);
        save.setFocusPainted(false);
        save.addActionListener(e -> {
            updateUserApi(nameField.getText(), new String(passField.getPassword()));
            d.dispose();
        });
        
        JButton cancel = new JButton("Cancelar");
        cancel.setBackground(BTN_RED);
        cancel.setFocusPainted(false);
        cancel.addActionListener(e -> d.dispose());

        btnPanel.add(save); btnPanel.add(cancel);

        d.add(contentPanel, BorderLayout.CENTER);
        d.add(btnPanel, BorderLayout.SOUTH);
        d.setVisible(true);
    }

    private void updateUserApi(String name, String pass) {
        new Thread(() -> {
            try {
                URL url = new URL("https://ioc.ferter.es/api/users/" + userId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST"); 
                conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                
                JSONObject json = new JSONObject();
                json.put("name", name);
                if(!pass.isEmpty()) json.put("password", pass);
                
                OutputStream os = conn.getOutputStream();
                os.write(json.toString().getBytes());
                os.close();
                
                if(conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, "Datos actualizados."));
                }
            } catch(Exception ex) { ex.printStackTrace(); }
        }).start();
    }

    // ==========================================================================
    // SECCIÓN: ALERTAS DE GASTO
    // ==========================================================================
    
    private void saveLocalAlerts() {
        try (FileWriter file = new FileWriter(ALERTS_FILE)) {
            JSONArray arr = new JSONArray();
            for(SpendLimitAlert a : activeAlerts) {
                JSONObject obj = new JSONObject();
                obj.put("id", a.salaId);
                obj.put("name", a.salaName);
                obj.put("limit", a.limit);
                arr.put(obj);
            }
            file.write(arr.toString());
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadLocalAlerts() {
        File f = new File(ALERTS_FILE);
        if(!f.exists()) return;
        try (BufferedReader reader = new BufferedReader(new FileReader(f))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while((line = reader.readLine()) != null) sb.append(line);
            JSONArray arr = new JSONArray(sb.toString());
            activeAlerts.clear();
            for(int i=0; i<arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                activeAlerts.add(new SpendLimitAlert(obj.getInt("id"), obj.getString("name"), obj.getDouble("limit")));
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private void addAlertsSection(JPanel mainPanel) {
        addSectionLabel(mainPanel, "Límite de Gastos (Alertas)");

        JButton addAlertBtn = new JButton("Añadir Alerta");
        addAlertBtn.setBackground(BTN_BLUE);
        addAlertBtn.setFocusPainted(false);
        addAlertBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        addAlertBtn.addActionListener(e -> openAddAlertDialog());
        mainPanel.add(addAlertBtn);
        mainPanel.add(Box.createVerticalStrut(10));

        // NUEVO ORDEN: Sala, Gasto Mes, Límite, Restante, %
        alertsModel = new DefaultTableModel(new Object[]{"Sala", "Gasto Mes", "Límite", "Restante", "%"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        alertsTable = setupTable(alertsModel);
        
        // Configurar Anchos
        alertsTable.getColumnModel().getColumn(0).setPreferredWidth(150); // Sala
        alertsTable.getColumnModel().getColumn(1).setPreferredWidth(80);
        alertsTable.getColumnModel().getColumn(2).setPreferredWidth(80);
        alertsTable.getColumnModel().getColumn(3).setPreferredWidth(80);
        alertsTable.getColumnModel().getColumn(4).setPreferredWidth(60);
        
        // Aplicar Renderer Personalizado a TODAS las columnas para el fondo
        AlertRowRenderer renderer = new AlertRowRenderer();
        for (int i = 0; i < alertsTable.getColumnCount(); i++) {
            alertsTable.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        // Panel de Botones (Editar y Eliminar)
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btnPanel.setBackground(BG_COLOR);
        
        JButton editAlertBtn = new JButton("Editar Seleccionada");
        editAlertBtn.setBackground(BTN_BLUE);
        editAlertBtn.addActionListener(e -> editSelectedAlert());
        
        JButton delAlertBtn = new JButton("Eliminar Seleccionada");
        delAlertBtn.setBackground(BTN_RED);
        delAlertBtn.addActionListener(e -> deleteSelectedAlert());
        
        btnPanel.add(editAlertBtn);
        btnPanel.add(delAlertBtn);

        JScrollPane scroll = new JScrollPane(alertsTable);
        styleScrollPane(scroll);
        mainPanel.add(scroll);
        mainPanel.add(Box.createVerticalStrut(5));
        mainPanel.add(btnPanel); // Añadido panel de botones
    }

    // --- Lógica Editar Alerta ---
    private void editSelectedAlert() {
        int row = alertsTable.getSelectedRow();
        if(row == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona una alerta para editar.");
            return;
        }
        
        SpendLimitAlert alert = activeAlerts.get(row);
        
        JDialog d = new JDialog(this, "Editar Límite", true);
        d.setSize(400, 200);
        d.setLocationRelativeTo(this);
        d.setLayout(new BorderLayout());
        
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(new EmptyBorder(20, 30, 10, 30));
        contentPanel.setBackground(BG_COLOR);
        
        JLabel infoLabel = new JLabel("Editar límite de gastos para la sala " + alert.salaName);
        infoLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        infoLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JTextField limitField = new JTextField(String.valueOf(alert.limit));
        limitField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        
        contentPanel.add(infoLabel);
        contentPanel.add(Box.createVerticalStrut(15));
        contentPanel.add(new JLabel("Nuevo Límite (€):"));
        contentPanel.add(limitField);
        
        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.CENTER));
        pBtn.setBackground(BG_COLOR);
        JButton save = new JButton("Guardar Cambios"); save.setBackground(BTN_BLUE);
        JButton cancel = new JButton("Cancelar"); cancel.setBackground(BTN_RED);
        
        pBtn.add(save); pBtn.add(cancel);
        d.add(contentPanel, BorderLayout.CENTER);
        d.add(pBtn, BorderLayout.SOUTH);
        
        cancel.addActionListener(e -> d.dispose());
        
        save.addActionListener(e -> {
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    try {
                        double newLimit = Double.parseDouble(limitField.getText().replace(",", "."));
                        
                        // Validar contra gasto actual
                        double currentSpend = fetchCurrentSpendingSync(alert.salaId);
                        if(newLimit <= currentSpend) {
                            JOptionPane.showMessageDialog(d, "El límite debe ser mayor al gasto actual (" + String.format("%.2f", currentSpend) + "€).", "Error", JOptionPane.ERROR_MESSAGE);
                            return null;
                        }
                        
                        // Actualizar
                        alert.limit = newLimit;
                        saveLocalAlerts();
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(d, "Límite actualizado.");
                            d.dispose();
                            updateAlertsTable();
                        });
                        
                    } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(d, "Número inválido."); }
                    catch (Exception ex) { JOptionPane.showMessageDialog(d, "Error: " + ex.getMessage()); }
                    return null;
                }
            }.execute();
        });
        d.setVisible(true);
    }

    // --- Lógica Eliminar Alerta ---
    private void deleteSelectedAlert() {
        int row = alertsTable.getSelectedRow();
        if(row != -1) {
            int confirm = JOptionPane.showConfirmDialog(this, "¿Borrar esta alerta?", "Confirmar", JOptionPane.YES_NO_OPTION);
            if(confirm == JOptionPane.YES_OPTION) {
                activeAlerts.remove(row);
                saveLocalAlerts();
                updateAlertsTable();
            }
        } else {
            JOptionPane.showMessageDialog(this, "Selecciona una fila para eliminar.");
        }
    }

    private void loadSalasAndAlerts() {
        new Thread(() -> {
            try {
                URL url = new URL("https://ioc.ferter.es/api/salas/me");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestMethod("GET");
                
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while((line=in.readLine())!=null) sb.append(line);
                
                JSONObject json = new JSONObject(sb.toString());
                if(json.optInt("status")==1) {
                    availableSalas = json.getJSONArray("salas");
                    salaMap.clear();
                    for(int i=0; i<availableSalas.length(); i++) {
                        JSONObject s = availableSalas.getJSONObject(i);
                        salaMap.put(s.getString("sala_name"), s.getInt("sala_id"));
                    }
                }
                updateAlertsTable();
            } catch(Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void openAddAlertDialog() {
        if(salaMap.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No tienes salas.");
            return;
        }
        JDialog d = new JDialog(this, "Nueva Alerta", true);
        d.setSize(400, 250);
        d.setLocationRelativeTo(this);
        d.setLayout(new BorderLayout());
        
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBorder(new EmptyBorder(20, 30, 10, 30));
        contentPanel.setBackground(BG_COLOR);
        
        JComboBox<String> combo = new JComboBox<>(salaMap.keySet().toArray(new String[0]));
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        
        JTextField limitField = new JTextField();
        limitField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        
        JLabel lSala = new JLabel("Selecciona Sala:"); lSala.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lLimit = new JLabel("Límite Mensual (€):"); lLimit.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        contentPanel.add(lSala); contentPanel.add(combo);
        contentPanel.add(Box.createVerticalStrut(15));
        contentPanel.add(lLimit); contentPanel.add(limitField);
        
        JPanel pBtn = new JPanel(new FlowLayout(FlowLayout.CENTER));
        pBtn.setBackground(BG_COLOR);
        
        JButton activate = new JButton("Activar alarma"); activate.setBackground(BTN_BLUE);
        JButton back = new JButton("Cancelar"); back.setBackground(BTN_RED);
        back.addActionListener(e->d.dispose());
        
        pBtn.add(activate); pBtn.add(back);
        d.add(contentPanel, BorderLayout.CENTER);
        d.add(pBtn, BorderLayout.SOUTH);

        activate.addActionListener(e -> {
            new SwingWorker<Void, Void>() {
                @Override protected Void doInBackground() {
                    try {
                        double limit = Double.parseDouble(limitField.getText().replace(",", "."));
                        String salaName = (String) combo.getSelectedItem();
                        int salaId = salaMap.get(salaName);
                        
                        // 1. Validar duplicados
                        for(SpendLimitAlert a : activeAlerts) {
                            if(a.salaId == salaId) {
                                JOptionPane.showMessageDialog(d, "Ya tienes una alerta para esta sala.", "Error", JOptionPane.WARNING_MESSAGE);
                                return null;
                            }
                        }
                        
                        // 2. Validar contra gasto actual
                        double currentSpend = fetchCurrentSpendingSync(salaId);
                        if(limit <= currentSpend) {
                            JOptionPane.showMessageDialog(d, "El límite debe ser mayor al gasto actual (" + String.format("%.2f", currentSpend) + "€).", "Error", JOptionPane.ERROR_MESSAGE);
                            return null;
                        }
                        
                        activeAlerts.add(new SpendLimitAlert(salaId, salaName, limit));
                        saveLocalAlerts();
                        
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(d, "Alerta activada.");
                            d.dispose();
                            updateAlertsTable();
                        });
                    } catch(NumberFormatException ex) { JOptionPane.showMessageDialog(d, "Número inválido."); }
                    catch(Exception ex) { JOptionPane.showMessageDialog(d, "Error: " + ex.getMessage()); }
                    return null;
                }
            }.execute();
        });
        d.setVisible(true);
    }
    
    private double fetchCurrentSpendingSync(int salaId) throws Exception {
        URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId + "/0");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestProperty("Authorization", "Bearer " + token);
        conn.setRequestMethod("GET");
        if (conn.getResponseCode() != 200) throw new Exception("Error API " + conn.getResponseCode());
        
        BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String l; while((l=in.readLine())!=null) sb.append(l);
        JSONObject json = new JSONObject(sb.toString());
        if(json.has("sala")) {
            return json.getJSONObject("sala").optDouble("gastos", 0);
        }
        return 0;
    }

    private void updateAlertsTable() {
        new Thread(() -> {
            SwingUtilities.invokeLater(() -> alertsModel.setRowCount(0)); 
            for(SpendLimitAlert alert : activeAlerts) {
                try {
                    double finalGasto = fetchCurrentSpendingSync(alert.salaId);
                    SwingUtilities.invokeLater(() -> {
                        double pct = (alert.limit > 0) ? (finalGasto / alert.limit) * 100 : 0;
                        alertsModel.addRow(new Object[]{
                            alert.salaName, 
                            String.format("%.2f €", finalGasto),
                            String.format("%.2f €", alert.limit),
                            String.format("%.2f €", alert.limit - finalGasto),
                            String.format("%.1f %%", pct)
                        });
                    });
                } catch(Exception ex) { ex.printStackTrace(); }
            }
        }).start();
    }
    
    // --- RENDERER PERSONALIZADO PARA ALERTAS ---
    class AlertRowRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            
            String pctStr = (String) table.getModel().getValueAt(row, 4); // Columna % (índice 4)
            double pct = 0;
            try {
                pct = Double.parseDouble(pctStr.replace("%", "").replace(",", ".").trim());
            } catch (Exception e) {}

            if (pct > 100) {
                // Si pasa del 100%: Fondo rojo, texto negro negrita
                c.setBackground(BTN_RED);
                c.setForeground(Color.BLACK);
                c.setFont(c.getFont().deriveFont(Font.BOLD));
            } else if (pct > 80 && column == 4) {
                // Si entre 80 y 100: Solo texto rojo en columna %
                if (!isSelected) c.setBackground(Color.WHITE);
                c.setForeground(ALERT_TEXT_RED);
                c.setFont(c.getFont().deriveFont(Font.BOLD));
            } else {
                // Normal
                if (!isSelected) c.setBackground(Color.WHITE);
                c.setForeground(Color.BLACK);
                c.setFont(c.getFont().deriveFont(Font.PLAIN));
            }
            
            // Mantener la selección visible si se selecciona
            if (isSelected) {
                c.setBackground(table.getSelectionBackground());
                c.setForeground(table.getSelectionForeground());
            }
            
            return c;
        }
    }

    // ==========================================================================
    // SECCIÓN: INVITACIONES
    // ==========================================================================

    private void loadReceivedInvitations() {
        SwingUtilities.invokeLater(() -> receivedModel.setRowCount(0));
        new Thread(() -> {
            try {
                URL url = new URL("https://ioc.ferter.es/api/invitaciones/recibidas");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Accept", "application/json");

                if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) response.append(line);
                    in.close();

                    JSONObject jsonResponse = new JSONObject(response.toString());
                    if ("1".equals(jsonResponse.optString("status"))) {
                        JSONArray invitaciones = jsonResponse.optJSONArray("invitaciones");
                        if (invitaciones != null) {
                            SwingUtilities.invokeLater(() -> {
                                for (int i = 0; i < invitaciones.length(); i++) {
                                    JSONObject inv = invitaciones.getJSONObject(i);
                                    receivedModel.addRow(new Object[]{
                                        inv.optString("sala", ""), 
                                        inv.optString("invitador", ""), 
                                        inv.getInt("id")
                                    });
                                }
                            });
                        }
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void loadSentInvitations() {
        SwingUtilities.invokeLater(() -> sentModel.setRowCount(0));
        new Thread(() -> {
            try {
                URL url = new URL("https://ioc.ferter.es/api/invitaciones/enviadas");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Accept", "application/json");

                if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null) response.append(line);
                    in.close();

                    JSONObject jsonResponse = new JSONObject(response.toString());
                    if ("1".equals(jsonResponse.optString("status"))) {
                        JSONArray invitaciones = jsonResponse.optJSONArray("invitaciones");
                        if (invitaciones != null) {
                            SwingUtilities.invokeLater(() -> {
                                for (int i = 0; i < invitaciones.length(); i++) {
                                    JSONObject inv = invitaciones.getJSONObject(i);
                                    sentModel.addRow(new Object[]{
                                        inv.optString("sala", ""), 
                                        inv.optString("invitado", ""), 
                                        inv.getInt("id")
                                    });
                                }
                            });
                        }
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    // --- RENDERERS Y EDITORS ---

    class ReceivedButtonRenderer extends JPanel implements TableCellRenderer {
        private final JButton acceptButton = new JButton("Aceptar");
        private final JButton rejectButton = new JButton("Rechazar");
        public ReceivedButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 5, 0));
            acceptButton.setBackground(BTN_BLUE);
            rejectButton.setBackground(BTN_RED);
            acceptButton.setFocusPainted(false);
            rejectButton.setFocusPainted(false);
            add(acceptButton); add(rejectButton);
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            return this;
        }
    }

    class ReceivedButtonEditor extends DefaultCellEditor {
        protected JPanel panel;
        protected JButton acceptButton, rejectButton;
        private int invitationId;

        public ReceivedButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            acceptButton = new JButton("Aceptar");
            rejectButton = new JButton("Rechazar");
            acceptButton.setBackground(BTN_BLUE);
            rejectButton.setBackground(BTN_RED);
            
            panel.add(acceptButton); panel.add(rejectButton);

            acceptButton.addActionListener(e -> respondInvitation(true));
            rejectButton.addActionListener(e -> respondInvitation(false));
        }

        private void respondInvitation(boolean accept) {
            fireEditingStopped();
            new Thread(() -> {
                try {
                    URL url = new URL("https://ioc.ferter.es/api/invitaciones/" + invitationId);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setDoOutput(true);
                    JSONObject json = new JSONObject(); json.put("respuesta", accept);
                    OutputStream os = conn.getOutputStream();
                    os.write(json.toString().getBytes());
                    os.close();
                    
                    if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                        loadReceivedInvitations(); 
                    } else {
                        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Error al responder."));
                    }
                } catch (Exception ex) { ex.printStackTrace(); }
            }).start();
        }

        @Override public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            invitationId = (int) value;
            return panel;
        }
        @Override public Object getCellEditorValue() { return null; }
    }

    class SentButtonRenderer extends JPanel implements TableCellRenderer {
        private final JButton cancelButton = new JButton("Cancelar");
        public SentButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 5, 0));
            cancelButton.setBackground(BTN_RED);
            cancelButton.setFocusPainted(false);
            add(cancelButton);
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            return this;
        }
    }

    class SentButtonEditor extends DefaultCellEditor {
        protected JPanel panel;
        protected JButton cancelButton;
        private int invitationId;

        public SentButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            cancelButton = new JButton("Cancelar");
            cancelButton.setBackground(BTN_RED);
            panel.add(cancelButton);
            cancelButton.addActionListener(e -> cancelInvitation());
        }

        private void cancelInvitation() {
            fireEditingStopped();
            new Thread(() -> {
                try {
                    URL url = new URL("https://ioc.ferter.es/api/invitaciones/" + invitationId);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("DELETE");
                    conn.setRequestProperty("Authorization", "Bearer " + token);
                    conn.setRequestProperty("Accept", "application/json");
                    if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                        loadSentInvitations();
                    }
                } catch (Exception ex) { ex.printStackTrace(); }
            }).start();
        }

        @Override public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            invitationId = (int) value;
            return panel;
        }
        @Override public Object getCellEditorValue() { return null; }
    }

    private static class SpendLimitAlert {
        int salaId; String salaName; double limit;
        public SpendLimitAlert(int id, String name, double l) { this.salaId = id; this.salaName = name; this.limit = l; }
    }
}