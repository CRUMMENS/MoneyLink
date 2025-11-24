package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

public class CreateRoom extends JFrame {

    private String token;
    private JTextField nameField;

    public CreateRoom(String token) {
        this.token = token;

        // --- CONFIGURACIÓN DE LA VENTANA ---
        setTitle("Crear nueva sala");
        setSize(500, 250);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(0, 204, 204));

        // --- TÍTULO ---
        JLabel titleLabel = new JLabel("Crear Nueva Sala", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(new Color(228, 228, 106));
        titleLabel.setBounds(50, 20, 400, 40);
        add(titleLabel);

        // --- NOMBRE DE LA SALA ---
        JLabel nameLabel = new JLabel("Nombre de la sala:");
        nameLabel.setBounds(50, 80, 150, 25);
        add(nameLabel);

        nameField = new JTextField();
        nameField.setBounds(200, 80, 200, 25);
        add(nameField);

        // --- BOTÓN CREAR ---
        JButton createButton = new JButton("Crear");
        createButton.setBounds(150, 140, 100, 30);
        styleButton(createButton);
        add(createButton);

        // --- BOTÓN ATRÁS ---
        JButton backButton = new JButton("Atrás");
        backButton.setBounds(270, 140, 100, 30);
        styleButton(backButton);
        backButton.addActionListener(e -> dispose());
        add(backButton);

        // --- ACCIÓN DEL BOTÓN CREAR ---
        createButton.addActionListener(e -> {
            String roomName = nameField.getText().trim();
            if (roomName.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Introduce un nombre de sala");
                return;
            }
            createNewRoom(roomName);
        });
    }

    // --- ESTILO BOTONES ---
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

    // --- CREAR SALA ---
    private void createNewRoom(String roomName) {
        try {
            URL url = new URL("https://ioc.ferter.es/api/salas");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setDoOutput(true);

            JSONObject json = new JSONObject();
            json.put("name", roomName);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = json.toString().getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_CREATED) {
                JOptionPane.showMessageDialog(this, "Sala creada correctamente");
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Error al crear sala, código: " + responseCode);
            }
            conn.disconnect();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Excepción al crear sala: " + e.getMessage());
        }
    }
}
