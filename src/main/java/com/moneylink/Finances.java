package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;

public class Finances extends JFrame {

    private String token;
    private int salaId;
    private String salaName;
    private JSONArray salasArray;
    private JPanel movementsPanel;
    private JLabel totalLabel, ingresosLabel, gastosLabel;
    private JComboBox<String> salasCombo, mesCombo;
    private Map<String, Integer> categoriasMap = new HashMap<>();

    public Finances(String token) {
        this.token = token;

        setTitle("Finanzas");
        setSize(560, 720);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(0, 204, 204));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        initUI();
        loadCategorias();
        loadSalas(); // carga la primera sala automáticamente
    }

    private void initUI() {
        // --- COMBO SALAS ---
        JLabel salaLabel = new JLabel("Sala:");
        salaLabel.setBounds(15, 20, 40, 25);
        add(salaLabel);

        salasCombo = new JComboBox<>();
        salasCombo.setBounds(60, 20, 180, 25);
        add(salasCombo);

        // --- COMBO MESES ---
        JLabel mesLabel = new JLabel("Mes:");
        mesLabel.setBounds(250, 20, 40, 25);
        add(mesLabel);

        mesCombo = new JComboBox<>();
        mesCombo.setBounds(290, 20, 190, 25);
        add(mesCombo);
        llenarMeses();
        mesCombo.addActionListener(e -> loadFinances());

        // --- TOTAL ---
        totalLabel = new JLabel("Total: 0 €", SwingConstants.CENTER);
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
        totalLabel.setForeground(new Color(0, 0, 128));
        totalLabel.setBounds(80, 60, 400, 60);
        add(totalLabel);

        // --- PANEL MOVIMIENTOS ---
        movementsPanel = new JPanel();
        movementsPanel.setLayout(new BoxLayout(movementsPanel, BoxLayout.Y_AXIS));
        movementsPanel.setBackground(new Color(0, 204, 204));

        JScrollPane scrollPane = new JScrollPane(movementsPanel);
        scrollPane.setBounds(25, 130, 500, 430);
        scrollPane.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane);

        // --- RESUMEN INGRESOS/GASTOS ---
        JPanel resumenPanel = new JPanel(new GridLayout(1, 2));
        resumenPanel.setBounds(25, 570, 500, 30);
        resumenPanel.setBackground(new Color(230, 255, 255));
        resumenPanel.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        ingresosLabel = new JLabel("Ingresos: 0 €", SwingConstants.CENTER);
        ingresosLabel.setForeground(new Color(0, 128, 0));
        resumenPanel.add(ingresosLabel);

        gastosLabel = new JLabel("Gastos: 0 €", SwingConstants.CENTER);
        gastosLabel.setForeground(Color.RED);
        resumenPanel.add(gastosLabel);

        add(resumenPanel);

        // --- BOTONES INFERIORES ---
        JButton addButton = new JButton("Añadir movimiento");
        addButton.setBackground(new Color(204, 255, 204));
        addButton.setBounds(150, 610, 150, 30);
        add(addButton);
        addButton.addActionListener(e -> openNewMovementWindow());

        JButton backButton = new JButton("Atrás");
        backButton.setBackground(new Color(255, 204, 204));
        backButton.setBounds(320, 610, 100, 30);
        backButton.addActionListener(e -> dispose());
        add(backButton);
    }

    // -------------------- Rellena el combo de meses --------------------
    private void llenarMeses() {
        mesCombo.removeAllItems();
        String[] meses = { "enero", "febrero", "marzo", "abril", "mayo", "junio",
                "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre" };

        Calendar cal = Calendar.getInstance();
        int mesActual = cal.get(Calendar.MONTH);

        for (int i = -3; i <= 1; i++) {
            int mesCalc = (mesActual + i + 12) % 12;
            String nombreMes = meses[mesCalc].substring(0, 1).toUpperCase() + meses[mesCalc].substring(1);
            mesCombo.addItem(nombreMes);
        }
        mesCombo.setSelectedIndex(3); // mes actual
    }

    // -------------------- Cargar categorías --------------------
    private void loadCategorias() {
        try {
            URL url = new URL("https://ioc.ferter.es/api/categories");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();

            JSONObject json = new JSONObject(response.toString());
            if (json.optInt("status") == 1) {
                JSONArray cats = json.getJSONArray("categories");
                categoriasMap.clear();
                for (int i = 0; i < cats.length(); i++) {
                    JSONObject c = cats.getJSONObject(i);
                    String nombre = c.getString("name");
                    int id = c.getInt("id");
                    categoriasMap.put(nombre, id);
                }
            } else {
                throw new Exception("Error al obtener categorías: " + json.optString("message"));
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar categorías: " + e.getMessage());
            categoriasMap.clear();
            categoriasMap.put("Comida", 1); // fallback
        }
    }

    // -------------------- Cargar salas --------------------
    private void loadSalas() {
        try {
            URL url = new URL("https://ioc.ferter.es/api/salas/me");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();

            JSONObject json = new JSONObject(response.toString());
            if (json.getInt("status") == 1) {
                salasArray = json.getJSONArray("salas");
                salasCombo.removeAllItems();
                for (int i = 0; i < salasArray.length(); i++) {
                    JSONObject s = salasArray.getJSONObject(i);
                    salasCombo.addItem(s.getString("sala_name"));
                }

                // Selecciona la primera sala por defecto
                if (salasArray.length() > 0) {
                    JSONObject firstSala = salasArray.getJSONObject(0);
                    salaId = firstSala.getInt("sala_id");
                    salaName = firstSala.getString("sala_name");
                    salasCombo.setSelectedIndex(0);
                    loadFinances();
                }

                salasCombo.addActionListener(e -> {
                    int index = salasCombo.getSelectedIndex();
                    if (index >= 0) {
                        JSONObject selected = salasArray.getJSONObject(index);
                        salaId = selected.getInt("sala_id");
                        salaName = selected.getString("sala_name");
                        loadFinances();
                    }
                });
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar salas: " + e.getMessage());
        }
    }

    // -------------------- Cargar finanzas y tiquets --------------------
    private void loadFinances() {
        movementsPanel.removeAll();
        totalLabel.setText("Total: 0 €");
        ingresosLabel.setText("Ingresos: 0 €");
        gastosLabel.setText("Gastos: 0 €");

        try {
            int mesSeleccionado = mesCombo.getSelectedIndex() - 3;
            URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId + "/" + mesSeleccionado);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestMethod("GET");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();

            JSONObject jsonResponse = new JSONObject(response.toString());
            if (!jsonResponse.has("sala")) {
                movementsPanel.add(new JLabel("No hay datos disponibles para esta sala."));
                movementsPanel.revalidate();
                movementsPanel.repaint();
                return;
            }

            JSONObject salaObj = jsonResponse.getJSONObject("sala");
            double ingresos = salaObj.optDouble("ingresos", 0);
            double gastos = salaObj.optDouble("gastos", 0);
            double balance = salaObj.optDouble("balance", ingresos - gastos);

            totalLabel.setText("Total: " + String.format("%.2f", balance) + " €");
            ingresosLabel.setText("Ingresos: " + String.format("%.2f", ingresos) + " €");
            gastosLabel.setText("Gastos: " + String.format("%.2f", gastos) + " €");

            JSONArray tickets = salaObj.optJSONArray("tiquets");
            if (tickets == null || tickets.length() == 0) {
                JLabel emptyLabel = new JLabel("No hay movimientos en este mes.");
                emptyLabel.setFont(new Font("Segoe UI", Font.ITALIC, 14));
                movementsPanel.add(emptyLabel);
            } else {
                SimpleDateFormat originalFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                SimpleDateFormat newFormat = new SimpleDateFormat("dd/MM/yyyy");

                for (int i = 0; i < tickets.length(); i++) {
                    JSONObject t = tickets.getJSONObject(i);
                    String desc = t.optString("description", "(sin descripción)");
                    double amount = t.optDouble("amount", 0);
                    boolean ingreso = t.optBoolean("es_ingreso", true);
                    String usuario = t.optString("user_name", "Desconocido");
                    String categoria = t.optString("category_name", "N/A");
                    String fecha = t.optString("created_at", "—");
                    int ticketId = t.optInt("id", -1);

                    try { fecha = newFormat.format(originalFormat.parse(fecha)); } catch (Exception ignored) {}

                    // PANEL MOVIMIENTO
                    JPanel ticketPanel = new JPanel(new BorderLayout());
                    ticketPanel.setBackground(new Color(220, 255, 255));
                    ticketPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY));
                    ticketPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
                    ticketPanel.setPreferredSize(new Dimension(450, 28));

                    JLabel label = new JLabel(desc + " — " + String.format("%.2f", amount) + " €");
                    label.setFont(new Font("Segoe UI", Font.BOLD, 12));
                    label.setForeground(ingreso ? new Color(0, 128, 0) : Color.RED);
                    label.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
                    ticketPanel.add(label, BorderLayout.CENTER);

                    // BOTÓN + INFO
                    JButton infoButton = new JButton("+ info");
                    infoButton.setBackground(new Color(240, 240, 240));
                    infoButton.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                    infoButton.setPreferredSize(new Dimension(80, 24));
                    infoButton.setFocusPainted(false);
                    ticketPanel.add(infoButton, BorderLayout.EAST);

                    // PANEL DETALLES
                    JPanel detailsPanel = new JPanel(new GridLayout(5, 1, 0, 3));
                    detailsPanel.setBackground(new Color(250, 250, 250));
                    detailsPanel.setBorder(BorderFactory.createEmptyBorder(8, 40, 8, 40));
                    detailsPanel.setVisible(false);
                    detailsPanel.setMaximumSize(new Dimension(350, 200));

                    JLabel userLabel = new JLabel("Usuario: " + usuario, SwingConstants.CENTER);
                    JLabel catLabel = new JLabel("Categoría: " + categoria, SwingConstants.CENTER);
                    JLabel descLabel = new JLabel("Descripción: " + desc, SwingConstants.CENTER);
                    JLabel dateLabel = new JLabel("Fecha: " + fecha, SwingConstants.CENTER);

                    Font infoFont = new Font("Segoe UI", Font.PLAIN, 12);
                    userLabel.setFont(infoFont);
                    catLabel.setFont(infoFont);
                    descLabel.setFont(infoFont);
                    dateLabel.setFont(infoFont);

                    detailsPanel.add(userLabel);
                    detailsPanel.add(catLabel);
                    detailsPanel.add(descLabel);
                    detailsPanel.add(dateLabel);

                    // BOTONES EDITAR Y BORRAR
                    JPanel botonesPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
                    botonesPanel.setBackground(new Color(250, 250, 250));

                    JButton editarButton = new JButton("Editar");
                    editarButton.setBackground(new Color(204, 229, 255));
                    editarButton.addActionListener(ev -> 
                        openEditMovementDialog(ticketId, desc, amount, ingreso, categoria)
                    );

                    JButton borrarButton = new JButton("Borrar");
                    borrarButton.setBackground(new Color(255, 204, 204));
                    borrarButton.addActionListener(ev -> {
                        int confirm = JOptionPane.showConfirmDialog(this,
                                "¿Seguro que quieres borrar este movimiento?",
                                "Confirmar borrado", JOptionPane.YES_NO_OPTION);
                        if (confirm == JOptionPane.YES_OPTION) {
                            try {
                                URL deleteUrl = new URL("https://ioc.ferter.es/api/tiquets/" + ticketId);
                                HttpURLConnection delConn = (HttpURLConnection) deleteUrl.openConnection();
                                delConn.setRequestMethod("DELETE");
                                delConn.setRequestProperty("Authorization", "Bearer " + token);

                                int responseCode = delConn.getResponseCode();
                                if (responseCode == 200 || responseCode == 204) {
                                    JOptionPane.showMessageDialog(this, "Movimiento borrado correctamente");
                                    loadFinances();
                                } else {
                                    JOptionPane.showMessageDialog(this, "No puedes Editar/Borrar si no eres el propietario del tiquet.");
                                }
                            } catch (Exception ex) {
                                JOptionPane.showMessageDialog(this, "Error al borrar: " + ex.getMessage());
                            }
                        }
                    });

                    botonesPanel.add(editarButton);
                    botonesPanel.add(borrarButton);
                    detailsPanel.add(botonesPanel);

                    infoButton.addActionListener(e -> {
                        detailsPanel.setVisible(!detailsPanel.isVisible());
                        movementsPanel.revalidate();
                        movementsPanel.repaint();
                    });

                    movementsPanel.add(ticketPanel);
                    movementsPanel.add(detailsPanel);
                }
            }

        } catch (Exception e) {
            JLabel errorLabel = new JLabel("Error al cargar movimientos: " + e.getMessage());
            movementsPanel.add(errorLabel);
        }

        movementsPanel.revalidate();
        movementsPanel.repaint();
    }

    // -------------------- Añadir movimiento --------------------
    private void openNewMovementWindow() {
        JDialog dialog = new JDialog(this, "Añadir movimiento", true);
        dialog.setSize(400, 200);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new GridLayout(5, 2, 5, 5));

        JTextField amountField = new JTextField();
        JComboBox<String> typeCombo = new JComboBox<>(new String[]{"Ingreso", "Gasto"});
        JComboBox<String> categoryCombo = new JComboBox<>();
        for (String nombre : categoriasMap.keySet()) {
            categoryCombo.addItem(nombre);
        }
        JTextField descriptionField = new JTextField();

        JButton saveBtn = new JButton("Guardar");
        saveBtn.setBackground(new Color(204, 255, 204));
        JButton cancelBtn = new JButton("Cancelar");
        cancelBtn.setBackground(new Color(255, 204, 204));

        dialog.add(new JLabel("Importe:")); dialog.add(amountField);
        dialog.add(new JLabel("Tipo:")); dialog.add(typeCombo);
        dialog.add(new JLabel("Categoría:")); dialog.add(categoryCombo);
        dialog.add(new JLabel("Descripción:")); dialog.add(descriptionField);
        dialog.add(saveBtn); dialog.add(cancelBtn);

        cancelBtn.addActionListener(e -> dialog.dispose());

        saveBtn.addActionListener(e -> {
            try {
                double amount = Double.parseDouble(amountField.getText());
                boolean esIngreso = typeCombo.getSelectedItem().toString().equals("Ingreso");
                String categoria = (String) categoryCombo.getSelectedItem();
                String descripcion = descriptionField.getText();

                JSONObject body = new JSONObject();
                body.put("sala_id", salaId);
                body.put("category_id", categoriasMap.getOrDefault(categoria, 1));
                body.put("es_ingreso", esIngreso);
                body.put("description", descripcion);
                body.put("amount", amount);

                URL url = new URL("https://ioc.ferter.es/api/tiquets");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                os.close();

                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();

                JSONObject res = new JSONObject(response.toString());
                if (res.optInt("status") == 1) {
                    JOptionPane.showMessageDialog(dialog, "Movimiento añadido correctamente");
                    dialog.dispose();
                    loadFinances();
                } else {
                    JOptionPane.showMessageDialog(dialog, "Error al añadir movimiento: " + res.optString("message"));
                }

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
            }
        });

        dialog.setVisible(true);
    }

    // -------------------- Editar movimiento --------------------
    private void openEditMovementDialog(int ticketId, String desc, double amount, boolean ingreso, String categoria) {
        JDialog editDialog = new JDialog(this, "Editar movimiento", true);
        editDialog.setSize(400, 220);
        editDialog.setLocationRelativeTo(this);
        editDialog.setLayout(new GridLayout(5, 2, 5, 5));

        // --- Campos editables  ---
        JTextField descField = new JTextField(desc);
        JTextField amountField = new JTextField(String.valueOf(amount));
        JComboBox<String> typeComboLocal = new JComboBox<>(new String[]{"Ingreso", "Gasto"});
        typeComboLocal.setSelectedItem(ingreso ? "Ingreso" : "Gasto");

        JComboBox<String> categoryComboLocal = new JComboBox<>();
        for (String nombre : categoriasMap.keySet()) categoryComboLocal.addItem(nombre);
        categoryComboLocal.setSelectedItem(categoria);

        JButton guardarBtn = new JButton("Guardar");
        guardarBtn.setBackground(new Color(204, 255, 204));
        JButton cancelarBtn = new JButton("Cancelar");
        cancelarBtn.setBackground(new Color(255, 204, 204));

        // --- Añadir componentes ---
        editDialog.add(new JLabel("Descripción:"));
        editDialog.add(descField);
        editDialog.add(new JLabel("Importe:"));
        editDialog.add(amountField);
        editDialog.add(new JLabel("Tipo:"));
        editDialog.add(typeComboLocal);
        editDialog.add(new JLabel("Categoría:"));
        editDialog.add(categoryComboLocal);
        editDialog.add(guardarBtn);
        editDialog.add(cancelarBtn);

        cancelarBtn.addActionListener(e2 -> editDialog.dispose());

        guardarBtn.addActionListener(e2 -> {
            try {
                JSONObject editado = new JSONObject();
                editado.put("description", descField.getText());
                editado.put("amount", Double.parseDouble(amountField.getText()));
                editado.put("es_ingreso", typeComboLocal.getSelectedItem().toString().equals("Ingreso"));
                editado.put("category_id", categoriasMap.getOrDefault(categoryComboLocal.getSelectedItem().toString(), 1));

                URL url = new URL("https://ioc.ferter.es/api/tiquets/" + ticketId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(editado.toString().getBytes(StandardCharsets.UTF_8));
                }

                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();

                JSONObject res = new JSONObject(response.toString());
                if (res.optInt("status") == 1 || res.optString("status").equals("1")) {
                    JOptionPane.showMessageDialog(editDialog, "Movimiento actualizado correctamente");
                    editDialog.dispose();
                    loadFinances();
                } else {
                    JOptionPane.showMessageDialog(editDialog, "Error al editar movimiento: " + res.optString("message"));
                }

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(editDialog, "No puedes Editar/Borrar si no eres el propietario del tiquet." );
            }
        });

        editDialog.setVisible(true);
    }


}
