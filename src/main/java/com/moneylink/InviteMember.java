package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import org.json.JSONObject;

public class InviteMember extends JFrame {

    private String token;
    private int salaId;
    private String salaName;

    public InviteMember(String token, int salaId, String salaName) {
        this.token = token;
        this.salaId = salaId;
        this.salaName = salaName;

        // --- CONFIGURACIÓN DE LA VENTANA ---
        setTitle("Editar miembros de " + salaName);
        setSize(500, 300);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(0, 204, 204)); 
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // --- CABECERA ---
        JLabel titleLabel = new JLabel("Invitar nuevos miembros a: " + salaName, SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(new Color(228, 228, 106)); // amarillo
        titleLabel.setBounds(50, 10, 400, 30);
        add(titleLabel);

        // --- MENSAJE ---
        JLabel messageLabel = new JLabel("¿Quieres invitar a nuevos miembros? Escribe su email:");
        messageLabel.setBounds(30, 60, 440, 25);
        messageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        add(messageLabel);

        // --- CAMPO EMAIL ---
        JTextField emailField = new JTextField();
        emailField.setBounds(30, 90, 300, 25);
        add(emailField);

        // --- BOTÓN ENVIAR INVITACIÓN ---
        JButton inviteButton = new JButton("Enviar invitación");
        inviteButton.setBounds(340, 90, 130, 25);
        inviteButton.setBackground(new Color(204, 229, 255)); 
        inviteButton.setFocusPainted(false);
        add(inviteButton);

        // --- BOTÓN CERRAR ---
        JButton closeButton = new JButton("Cerrar");
        closeButton.setBounds(200, 200, 100, 30);
        closeButton.setBackground(new Color(255, 204, 204));
        closeButton.setFocusPainted(false);
        closeButton.addActionListener(e -> dispose());
        add(closeButton);

        // --- ACCIÓN BOTÓN INVITAR ---
        inviteButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            if (email.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Introduce un email válido");
                return;
            }
            enviarInvitacion(email);
        });
    }

    private void enviarInvitacion(String email) {
        try {
            URL url = new URL("https://ioc.ferter.es/api/invitaciones");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setDoOutput(true);

            JSONObject json = new JSONObject();
            json.put("email_invitado", email);
            json.put("sala_id", salaId);

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = json.toString().getBytes("utf-8");
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                JOptionPane.showMessageDialog(this, "Invitación enviada correctamente");
            } else {
                JOptionPane.showMessageDialog(this, "Error al enviar invitación, código: " + responseCode);
            }

            conn.disconnect();
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Excepción al enviar invitación: " + e.getMessage());
        }
    }
}
