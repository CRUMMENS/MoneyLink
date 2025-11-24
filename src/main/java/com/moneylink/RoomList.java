package com.moneylink;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.net.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class RoomList extends JFrame {

    private String token;
    private JTable table;
    private DefaultTableModel model;

    public RoomList(String token) {
        this.token = token;

        // --- CONFIGURACIÓN DE LA VENTANA ---
        setTitle("Listado de Salas");
        setSize(500, 400);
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
        model = new DefaultTableModel(new Object[]{"ID", "Nombre", "Balance (€)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setRowHeight(24);

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        // --- BOTÓN ATRÁS ---
        JButton backButton = new JButton("Atrás");
        backButton.setBackground(new Color(255, 204, 204));
        backButton.setFocusPainted(false);
        backButton.addActionListener(e -> dispose());
        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(new Color(0, 204, 204));
        bottomPanel.add(backButton);
        add(bottomPanel, BorderLayout.SOUTH);

        // --- CARGAR SALAS ---
        loadRooms();
    }

    // -------------------- CARGAR SALAS --------------------
    private void loadRooms() {
        model.setRowCount(0);

        try {
            // Primero obtenemos la lista de salas del usuario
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
            System.out.println("Respuesta salas: " + jsonResponse.toString());

            if (jsonResponse.getString("status").equals("1")) {
                JSONArray salas = jsonResponse.getJSONArray("salas");

                for (int i = 0; i < salas.length(); i++) {
                    JSONObject sala = salas.getJSONObject(i);
                    int salaId = sala.getInt("sala_id");
                    String salaName = sala.getString("sala_name");

                    // Consultar balance actual de cada sala (mes actual => 0)
                    double balance = fetchRoomBalance(salaId, 0);
                    model.addRow(new Object[]{salaId, salaName, balance});
                }
            } else {
                JOptionPane.showMessageDialog(this, "No se pudieron obtener las salas");
            }

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error al cargar las salas: " + e.getMessage());
        }
    }

    // --- Método auxiliar: obtiene el balance de una sala en un mes ---
    private double fetchRoomBalance(int salaId, int mes) {
        try {
            URL url = new URL("https://ioc.ferter.es/api/salas/" + salaId + "/" + mes);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");
            conn.setDoOutput(true); // Necesario para POST, aunque no enviamos body

            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) response.append(line);
                in.close();

                JSONObject json = new JSONObject(response.toString());
                if (json.getString("status").equals("1")) {
                    JSONObject salaObj = json.getJSONObject("sala");
                    return salaObj.getDouble("balance");
                }
            } else {
                System.out.println("Error al obtener balance de sala " + salaId + ": " + responseCode);
            }

        } catch (Exception e) {
            System.out.println("Excepción al obtener balance de sala " + salaId + ": " + e.getMessage());
        }
        return 0.0;
    }
}