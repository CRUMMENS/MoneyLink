package com.moneylink;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class UserRooms extends JFrame {

    private String token;
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    public UserRooms(String token) {
        this.token = token;

        // --- CONFIGURACIÓN DE LA VENTANA ---
        setTitle("Listado de Salas");
        setSize(650, 400);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getContentPane().setBackground(new Color(0, 204, 204));

        // --- PANEL SUPERIOR CON TÍTULO ---
        JLabel titleLabel = new JLabel("Listado de Salas", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(new Color(228, 228, 106));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(titleLabel, BorderLayout.NORTH);

        // --- TABLA DE SALAS ---
        model = new DefaultTableModel(new Object[]{"ID", "Nombre", "Rol", "Balance (€)", "Acciones"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Integer.class;
                if (columnIndex == 3) return Double.class;
                return String.class;
            }
        };

        table = new JTable(model) {
            @Override
            public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
                Component c = super.prepareRenderer(renderer, row, column);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? new Color(245, 245, 245) : new Color(250, 250, 250));
                } else {
                    c.setBackground(new Color(220, 220, 220));
                }
                return c;
            }
        };

        table.getTableHeader().setReorderingAllowed(false);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setRowHeight(30);

        // --- ANCHOS DE COLUMNA AJUSTADOS ---
        table.getColumnModel().getColumn(0).setPreferredWidth(40);   // ID
        table.getColumnModel().getColumn(1).setPreferredWidth(150);  // Nombre 
        table.getColumnModel().getColumn(2).setPreferredWidth(60);   // Rol
        table.getColumnModel().getColumn(3).setPreferredWidth(80);   // Balance
        table.getColumnModel().getColumn(4).setPreferredWidth(180);  // Acciones

        // --- Centrar ID y Rol ---
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        table.getColumn("ID").setCellRenderer(centerRenderer);
        table.getColumn("Rol").setCellRenderer(centerRenderer);

        // --- Render y editor de botones ---
        table.getColumn("Acciones").setCellRenderer(new ButtonRenderer());
        table.getColumn("Acciones").setCellEditor(new ButtonEditor(new JCheckBox()));

        // --- TableRowSorter para ordenar por columnas ---
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        // --- PANEL INFERIOR CON BOTONES ---
        JButton createButton = new JButton("Crear sala");
        createButton.setBackground(new Color(204, 255, 204));
        createButton.setFocusPainted(false);

        JButton backButton = new JButton("Atrás");
        backButton.setBackground(new Color(255, 204, 204)); 
        backButton.setFocusPainted(false);
        backButton.addActionListener(e -> dispose());

        createButton.addActionListener(e -> {
            CreateRoom cr = new CreateRoom(token);
            cr.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    loadRooms();
                }
            });
            cr.setVisible(true);
        });

        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(new Color(0, 204, 204));
        bottomPanel.add(createButton);
        bottomPanel.add(backButton);
        add(bottomPanel, BorderLayout.SOUTH);

        loadRooms();
    }

    // -------------------- CARGAR SALAS --------------------
    private void loadRooms() {
        model.setRowCount(0);
        try {
            URL url = new URL("https://ioc.ferter.es/api/salas/me");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader in = new BufferedReader(new InputStreamReader(is, "utf-8"));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();
            conn.disconnect();

            JSONObject jsonResponse = new JSONObject(response.toString());
            if (jsonResponse.optString("status").equals("1")) {
                JSONArray salas = jsonResponse.getJSONArray("salas");
                for (int i = 0; i < salas.length(); i++) {
                    JSONObject sala = salas.getJSONObject(i);
                    int salaId = sala.getInt("sala_id");
                    String salaName = sala.getString("sala_name");
                    String roleName = sala.getString("role_name");
                    double balance = fetchRoomBalance(salaId, 0);
                    model.addRow(new Object[]{salaId, salaName, roleName, balance, "Acciones"});
                }
            } else {
                JOptionPane.showMessageDialog(this, "No se pudieron obtener las salas");
            }

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error al cargar las salas: " + e.getMessage());
        }
    }

    private double fetchRoomBalance(int salaId, int mes) {
        try {
            URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId + "/" + mes);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");

            int responseCode = conn.getResponseCode();
            InputStream is = (responseCode >= 200 && responseCode < 300) ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader in = new BufferedReader(new InputStreamReader(is, "utf-8"));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();

            JSONObject json = new JSONObject(response.toString());
            if (json.optString("status").equals("1")) {
                JSONObject salaObj = json.getJSONObject("sala");
                return salaObj.getDouble("balance");
            }
        } catch (Exception e) {
            System.out.println("Excepción al obtener balance de sala " + salaId + ": " + e.getMessage());
        }
        return 0.0;
    }

    private void editRoom(int row) {
        try {
            int salaId = (int) model.getValueAt(row, 0);
            String currentName = String.valueOf(model.getValueAt(row, 1));

            String newName = JOptionPane.showInputDialog(this, "Nuevo nombre para la sala:", currentName);
            if (newName == null || newName.trim().isEmpty()) return;

            URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setDoOutput(true);
            conn.setDoInput(true);
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
            conn.setRequestMethod("POST");

            String jsonBody = "{\"name\": \"" + newName + "\"}";
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonBody.getBytes("utf-8"));
            }

            int responseCode = conn.getResponseCode();
            InputStream is = (responseCode >= 200 && responseCode < 300) ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader in = new BufferedReader(new InputStreamReader(is, "utf-8"));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();

            if (responseCode >= 200 && responseCode < 300) {
                JOptionPane.showMessageDialog(this, "Sala actualizada correctamente.");
                loadRooms();
            } else {
                JOptionPane.showMessageDialog(this, "Error al actualizar la sala: " + response.toString());
            }

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    private void deleteRoom(int row) {
        try {
            int salaId = (int) model.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(this, "¿Seguro que deseas borrar esta sala?", "Confirmar", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;

            URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("DELETE");
            conn.setRequestProperty("Authorization", "Bearer " + token);

            int responseCode = conn.getResponseCode();
            InputStream is = (responseCode >= 200 && responseCode < 300) ? conn.getInputStream() : conn.getErrorStream();
            BufferedReader in = new BufferedReader(new InputStreamReader(is, "utf-8"));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();

            if (responseCode >= 200 && responseCode < 300) {
                JOptionPane.showMessageDialog(this, "Sala eliminada correctamente.");
                loadRooms();
            } else {
                JOptionPane.showMessageDialog(this, "Error al eliminar la sala: " + response.toString());
            }

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
        }
    }

    // --- Renderizador para los botones ---
    class ButtonRenderer extends JPanel implements TableCellRenderer {
        public ButtonRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 5, 0));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            removeAll();
            String role = (String) table.getValueAt(row, 2);
            if ("Admin".equalsIgnoreCase(role)) {
                JButton editButton = new JButton("Editar");
                JButton deleteButton = new JButton("Borrar");

                editButton.setFocusable(false);
                deleteButton.setFocusable(false);
                editButton.setPreferredSize(new Dimension(80, 25));
                deleteButton.setPreferredSize(new Dimension(85, 25));

                editButton.setBackground(new Color(204,255,255)); 
                deleteButton.setBackground(new Color(255,180,180));

                add(editButton);
                add(deleteButton);
            }
            return this;
        }
    }

    // --- Editor para los botones ---
    class ButtonEditor extends DefaultCellEditor {
        private JPanel panel;
        private int selectedRow;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            selectedRow = row;
            panel.removeAll();
            String role = (String) table.getValueAt(row, 2);
            if ("Admin".equalsIgnoreCase(role)) {
                JButton editButton = new JButton("Editar");
                JButton deleteButton = new JButton("Borrar");

                editButton.setPreferredSize(new Dimension(80, 25));
                deleteButton.setPreferredSize(new Dimension(85, 25));

                editButton.setBackground(new Color(210, 210, 255));
                deleteButton.setBackground(new Color(255, 120, 120));

                editButton.addActionListener(e -> {
                    fireEditingStopped();
                    editRoom(selectedRow);
                });
                deleteButton.addActionListener(e -> {
                    fireEditingStopped();
                    deleteRoom(selectedRow);
                });

                panel.add(editButton);
                panel.add(deleteButton);
            }
            return panel;
        }
    }
}
