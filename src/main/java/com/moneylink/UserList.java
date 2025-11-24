package com.moneylink;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

public class UserList extends JFrame {

    private final String token;
    private final int userId; // ¡NUEVO! Variable para almacenar el ID del administrador
    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;

    public UserList(String token, int userId) {
        this.token = token;
        this.userId = userId;

        setTitle("Listado de usuarios");
        setSize(800, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getContentPane().setBackground(new Color(0, 204, 204));
        setLayout(new BorderLayout());

        // --- Título ---
        JLabel titleLabel = new JLabel("Listado de usuarios", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(new Color(228, 228, 106));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(titleLabel, BorderLayout.NORTH);

        // --- Panel central ---
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(new Color(0, 204, 204));

        // --- Buscador ---
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.setBackground(new Color(0, 204, 204));
        JLabel searchLabel = new JLabel("Buscar:");
        JTextField searchField = new JTextField(20);
        searchPanel.add(searchLabel);
        searchPanel.add(searchField);
        centerPanel.add(searchPanel, BorderLayout.NORTH);

        // --- Tabla ---
        model = new DefaultTableModel(new Object[]{"ID", "Nombre", "Email", "Rol", "Acciones"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4; // Solo Acciones editable
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                if (columnIndex == 0) return Integer.class;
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

        // --- Anchos de columna ---
        table.getColumnModel().getColumn(0).setPreferredWidth(40);    // ID
        table.getColumnModel().getColumn(1).setPreferredWidth(150);  // Nombre
        table.getColumnModel().getColumn(2).setPreferredWidth(180);  // Email
        table.getColumnModel().getColumn(3).setPreferredWidth(60);   // Rol
        table.getColumnModel().getColumn(4).setPreferredWidth(160);  // Acciones

        // Centrar ID y Rol
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        table.getColumn("ID").setCellRenderer(centerRenderer);
        table.getColumn("Rol").setCellRenderer(centerRenderer);

        // Render y editor de botones
        table.getColumn("Acciones").setCellRenderer(new ButtonRenderer());
        table.getColumn("Acciones").setCellEditor(new ButtonEditor(new JCheckBox()));

        // --- Sorter para buscador ---
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                String text = searchField.getText();
                if (text.trim().length() == 0) sorter.setRowFilter(null);
                else sorter.setRowFilter(RowFilter.regexFilter("(?i)" + text, 1, 2, 3));
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        centerPanel.add(scrollPane, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        // --- Panel inferior ---
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(new Color(0, 204, 204));
        JButton createButton = new JButton("Añadir nuevo usuario");
        createButton.setBackground(new Color(204, 255, 204));
        createButton.setFocusPainted(false);
        createButton.addActionListener(e -> createUser());

        JButton backButton = new JButton("Atrás");
        backButton.setBackground(new Color(255, 204, 204));
        backButton.setFocusPainted(false);
        backButton.addActionListener(e -> {
            new HomeAdmin(token, userId).setVisible(true);
            dispose();
        });

        bottomPanel.add(createButton);
        bottomPanel.add(backButton);
        add(bottomPanel, BorderLayout.SOUTH);

        // --- Cargar usuarios ---
        loadUsers();
    }

    // -------------------- Cargar usuarios --------------------
    private void loadUsers() {
        model.setRowCount(0);
        try {
            URL url = new URL("https://ioc.ferter.es/api/users");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization", "Bearer " + token);

            BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) response.append(line);
            in.close();

            JSONArray users = new JSONObject(response.toString()).getJSONArray("users");

            for (int i = 0; i < users.length(); i++) {
                JSONObject user = users.getJSONObject(i);
                int id = user.getInt("id");
                String name = user.optString("name", "");
                String email = user.optString("email", "");
                String role = user.optString("role", "");
                model.addRow(new Object[]{id, name, email, role, "Acciones"});
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al cargar usuarios: " + e.getMessage());
        }
    }

    // -------------------- Crear usuario --------------------
    private void createUser() {
        JTextField nameField = new JTextField();
        JTextField emailField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JComboBox<String> roleBox = new JComboBox<>(new String[]{"USER", "ADMIN"});

        Object[] message = {"Nombre:", nameField, "Email:", emailField, "Contraseña:", passwordField, "Rol:", roleBox};
        int option = JOptionPane.showConfirmDialog(this, message, "Crear nuevo usuario", JOptionPane.OK_CANCEL_OPTION);

        if (option == JOptionPane.OK_OPTION) {
            try {
                JSONObject newUser = new JSONObject();
                newUser.put("name", nameField.getText());
                newUser.put("email", emailField.getText());
                newUser.put("password", passwordField.getText());
                newUser.put("role", roleBox.getSelectedItem().toString());

                URL url = new URL("https://ioc.ferter.es/api/users");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.getOutputStream().write(newUser.toString().getBytes(StandardCharsets.UTF_8));

                handleApiResponse(conn, "Usuario creado correctamente.");

            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error al crear usuario: " + e.getMessage());
            }
        }
    }

    // -------------------- Editar usuario --------------------
    private void editUser(int id) {
        try {
            int row = -1;
            for (int i = 0; i < table.getRowCount(); i++) {
                if ((int) table.getValueAt(i, 0) == id) { row = i; break; }
            }
            if (row == -1) return;

            String oldName = table.getValueAt(row, 1).toString();
            String oldEmail = table.getValueAt(row, 2).toString();
            String oldRole = table.getValueAt(row, 3).toString();

            JTextField nameField = new JTextField(oldName);
            JTextField emailField = new JTextField(oldEmail);
            JPasswordField passwordField = new JPasswordField();
            JComboBox<String> roleBox = new JComboBox<>(new String[]{"USER", "ADMIN"});
            roleBox.setSelectedItem(oldRole);

            Object[] message = {"Nombre:", nameField, "Email:", emailField, "Contraseña:", passwordField, "Rol:", roleBox};
            int option = JOptionPane.showConfirmDialog(this, message, "Editar usuario", JOptionPane.OK_CANCEL_OPTION);

            if (option == JOptionPane.OK_OPTION) {
                JSONObject editedUser = new JSONObject();
                editedUser.put("_method", "PATCH");
                if (!nameField.getText().equals(oldName)) editedUser.put("name", nameField.getText());
                if (!emailField.getText().equals(oldEmail)) editedUser.put("email", emailField.getText());
                String newPassword = new String(passwordField.getPassword());
                if (!newPassword.trim().isEmpty()) editedUser.put("password", newPassword);

                int newRoleId = roleBox.getSelectedItem().toString().equals("ADMIN") ? 1 : 2;
                int oldRoleId = oldRole.equals("ADMIN") ? 1 : 2;
                if (newRoleId != oldRoleId) editedUser.put("role_id", newRoleId);

                URL url = new URL("https://ioc.ferter.es/api/users/" + id);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                try (OutputStream os = conn.getOutputStream()) { os.write(editedUser.toString().getBytes(StandardCharsets.UTF_8)); }

                handleApiResponse(conn, "Usuario actualizado correctamente.");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error al editar usuario: " + e.getMessage());
        }
    }

    // -------------------- Eliminar usuario --------------------
    private void deleteUser(int id) {
        int confirm = JOptionPane.showConfirmDialog(this, "¿Seguro que quieres eliminar este usuario?", "Confirmar eliminación", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                URL url = new URL("https://ioc.ferter.es/api/users/" + id);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("DELETE");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                handleApiResponse(conn, "Usuario eliminado correctamente.");
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error al eliminar usuario: " + e.getMessage());
            }
        }
    }

    // -------------------- Manejar respuesta API --------------------
    private void handleApiResponse(HttpURLConnection conn, String successMessage) throws IOException {
        int responseCode = conn.getResponseCode();
        if (responseCode >= 200 && responseCode < 300) {
            JOptionPane.showMessageDialog(this, successMessage);
            loadUsers();
        } else {
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            StringBuilder errorResponse = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) errorResponse.append(line);
            reader.close();
            JOptionPane.showMessageDialog(this, "Error (" + responseCode + "): " + errorResponse.toString());
        }
    }

    // -------------------- Renderizador de botones --------------------
    private class ButtonRenderer extends JPanel implements TableCellRenderer {
        public ButtonRenderer() { setLayout(new FlowLayout(FlowLayout.CENTER, 5, 0)); }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            removeAll();
            JButton editButton = new JButton("Editar");
            JButton deleteButton = new JButton("Eliminar");
            editButton.setPreferredSize(new Dimension(70,25));
            deleteButton.setPreferredSize(new Dimension(85,25)); 
            editButton.setBackground(new Color(204,255,255));
            deleteButton.setBackground(new Color(255,180,180));
            add(editButton);
            add(deleteButton);
            return this;
        }
    }

    // -------------------- Editor de botones --------------------
    private class ButtonEditor extends DefaultCellEditor {
        private JPanel panel;
        private JButton editButton;
        private JButton deleteButton;
        private int selectedRow;

        public ButtonEditor(JCheckBox checkBox) {
            super(checkBox);
            panel = new JPanel(new FlowLayout(FlowLayout.CENTER,5,0));
            editButton = new JButton("Editar");
            deleteButton = new JButton("Eliminar");
            editButton.setPreferredSize(new Dimension(70,25));
            deleteButton.setPreferredSize(new Dimension(85,25)); 
            editButton.setBackground(new Color(204,255,255));
            deleteButton.setBackground(new Color(255,180,180));
            editButton.addActionListener(e -> { fireEditingStopped(); int id = (int)table.getValueAt(selectedRow,0); editUser(id); });
            deleteButton.addActionListener(e -> { fireEditingStopped(); int id = (int)table.getValueAt(selectedRow,0); deleteUser(id); });
            panel.add(editButton);
            panel.add(deleteButton);
        }

        @Override
        public Component getTableCellEditorComponent(JTable table,Object value,boolean isSelected,int row,int column){
            selectedRow = row;
            return panel;
        }
    }
}