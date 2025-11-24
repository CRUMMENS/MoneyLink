package com.moneylink;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import org.json.*;

public class EditMembers extends JFrame {

    private String token;
    private int salaId;
    private String salaName;
    private JTable table;
    private DefaultTableModel tableModel;
    private Members parent; 

    public EditMembers(String token, int salaId, String salaName, Members parent) {
        this.token = token;
        this.salaId = salaId;
        this.salaName = salaName;
        this.parent = parent;

        // --- CONFIGURACIÓN DE LA VENTANA ---
        setTitle("Editar miembros - " + salaName);
        setSize(500, 500);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(0, 204, 204));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // --- TÍTULO ---
        JLabel titleLabel = new JLabel("Miembros de " + salaName, SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));
        titleLabel.setForeground(new Color(228, 228, 106));
        titleLabel.setBounds(50, 10, 400, 30);
        add(titleLabel);

        // --- TABLA DE MIEMBROS ---
        tableModel = new DefaultTableModel(new Object[]{"ID", "Nombre", "Rol", "Acción"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 2 || column == 3;
            }
        };

        table = new JTable(tableModel);
        table.setRowHeight(30);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setGridColor(Color.LIGHT_GRAY);
        table.getColumnModel().getColumn(0).setMaxWidth(50);

        // --- Combo de roles  ---
        JComboBox<String> roleCombo = new JComboBox<>(new String[]{"USER", "ADMIN"});
        roleCombo.setBackground(new Color(255, 255, 204));
        roleCombo.setFont(new Font("Segoe UI", Font.BOLD, 13));
        table.getColumnModel().getColumn(2).setCellEditor(new DefaultCellEditor(roleCombo));

        // Renderer para mostrar el combo
        table.getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            JComboBox<String> combo = new JComboBox<>(new String[]{"USER", "ADMIN"});
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                combo.setSelectedItem(value);
                if (isSelected) combo.setBackground(new Color(204, 229, 255));
                else combo.setBackground(new Color(255, 255, 204));
                return combo;
            }
        });

            // --- BOTÓN ELIMINAR ---
        table.getColumnModel().getColumn(3).setCellRenderer(new ButtonRenderer());
        table.getColumnModel().getColumn(3).setCellEditor(new ButtonEditor(new JCheckBox()));

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBounds(20, 50, 450, 300);
        add(scrollPane);

        // --- BOTÓN APLICAR CAMBIOS ---
        JButton applyButton = new JButton("Aplicar cambios");
        applyButton.setBounds(150, 370, 200, 30);
        applyButton.setBackground(new Color(204, 229, 255));
        applyButton.setFocusPainted(false);
        applyButton.addActionListener(e -> aplicarCambios());
        add(applyButton);

        // --- BOTÓN ATRÁS ---
        JButton backButton = new JButton("Atrás");
        backButton.setBounds(200, 420, 100, 30);
        backButton.setBackground(new Color(255, 204, 204));
        backButton.setFocusPainted(false);
        backButton.addActionListener(e -> dispose());
        add(backButton);

        // --- CARGAR MIEMBROS ---
        loadMembers();
    }

    // -------------------- Cargar miembros --------------------
    public void loadMembers() {
        tableModel.setRowCount(0);
        try {
            URL url = new URL("https://ioc.ferter.es/api/salas/me");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();
            conn.disconnect();

            JSONObject jsonResponse = new JSONObject(response.toString());
            if (jsonResponse.getInt("status") == 1) {
                JSONArray salas = jsonResponse.getJSONArray("salas");
                for (int i = 0; i < salas.length(); i++) {
                    JSONObject sala = salas.getJSONObject(i);
                    if (sala.getInt("sala_id") == salaId) {
                        JSONArray members = sala.getJSONArray("otros_usuarios_sala");
                        for (int j = 0; j < members.length(); j++) {
                            JSONObject m = members.getJSONObject(j);
                            int id = m.getInt("id");
                            String name = m.getString("name");
                            String role = m.getString("sala_role").toUpperCase();
                            tableModel.addRow(new Object[]{id, name, role, "Eliminar"});
                        }
                        break;
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "No se pudieron obtener los miembros");
            }

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error al obtener miembros: " + e.getMessage());
        }
    }

    // -------------------- Aplicar cambios de rol --------------------
    private void aplicarCambios() {
        try {
            boolean cambiosRealizados = false;

            for (int i = 0; i < tableModel.getRowCount(); i++) {
                int userId = (int) tableModel.getValueAt(i, 0);
                String nuevoRole = ((String) tableModel.getValueAt(i, 2)).toLowerCase();

                int roleId = nuevoRole.equals("admin") ? 1 : 2;

                URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId + "/users/" + userId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();

                conn.setRequestMethod("POST");
                conn.setRequestProperty("X-HTTP-Method-Override", "PATCH");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                JSONObject payload = new JSONObject();
                payload.put("role_id", roleId);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.toString().getBytes("utf-8"));
                }

                int code = conn.getResponseCode();
                if (code >= 200 && code < 300) {
                    cambiosRealizados = true;
                } else {
                    BufferedReader err = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"));
                    StringBuilder errResp = new StringBuilder();
                    String line;
                    while ((line = err.readLine()) != null) errResp.append(line);
                    err.close();
                    JOptionPane.showMessageDialog(this,
                            "Error cambiando rol de usuario ID " + userId + ":\n" + errResp.toString());
                }
                conn.disconnect();
            }

            if (cambiosRealizados) {
                JOptionPane.showMessageDialog(this, "Roles actualizados correctamente");
                loadMembers();
                if (parent != null) parent.loadSalas();
            } else {
                JOptionPane.showMessageDialog(this, "No se realizaron cambios");
            }

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error al aplicar cambios: " + e.getMessage());
        }
    }

    // -------------------- Renderizador y editor de botón --------------------
    class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setOpaque(true);
            setBackground(new Color(255, 204, 204));
            setForeground(Color.BLACK);
        }
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            setText((value == null) ? "" : value.toString());
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        protected JButton button;
        private String label;
        private boolean clicked;
        private int selectedRow;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            button = new JButton();
            button.setOpaque(true);
            button.setBackground(new Color(255, 204, 204));
            button.setFont(new Font("Segoe UI", Font.BOLD, 13));
            button.addActionListener(e -> fireEditingStopped());
        }

        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            label = (value == null) ? "" : value.toString();
            button.setText(label);
            clicked = true;
            selectedRow = row;
            return button;
        }

        public Object getCellEditorValue() {
            if (clicked) {
                eliminarUsuario(selectedRow);
            }
            clicked = false;
            return label;
        }

        public boolean stopCellEditing() {
            clicked = false;
            return super.stopCellEditing();
        }

        private void eliminarUsuario(int row) {
            int userId = (int) tableModel.getValueAt(row, 0);
            if (userId == 0) return;
            int confirm = JOptionPane.showConfirmDialog(EditMembers.this,
                    "¿Seguro que quieres eliminar a este usuario de la sala?", "Confirmar",
                    JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;

            try {
                URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId + "/users/" + userId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("DELETE");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Accept", "application/json");

                int code = conn.getResponseCode();
                BufferedReader in;
                if (code >= 200 && code < 300) in = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"));
                else in = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"));

                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();
                conn.disconnect();

                JSONObject jsonResp = new JSONObject(response.toString());
                if (jsonResp.getInt("status") == 1) {
                    JOptionPane.showMessageDialog(EditMembers.this, jsonResp.getString("message"));
                    loadMembers();
                    if (parent != null) parent.loadSalas();
                } else {
                    JOptionPane.showMessageDialog(EditMembers.this, "Error: " + jsonResp.optString("message"));
                }

            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(EditMembers.this, "Error al eliminar usuario: " + e.getMessage());
            }
        }
    }
}
