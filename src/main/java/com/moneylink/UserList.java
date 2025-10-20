package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Scanner;

public class UserList extends JFrame {

    private String token;
    private JTextArea userArea;

    public UserList(String token) {
        
        this.token = token;
        
        setTitle("MoneyLink - Lista de Usuarios");
        setSize(500, 400);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(0, 204, 204)); 
        setLayout(null);

        // --- TÍTULO ---
        JLabel title = new JLabel("Usuarios Registrados", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(new Color(228, 228, 106)); 
        title.setBounds(100, 20, 300, 30);
        add(title);

        // --- ÁREA DE TEXTO CON SCROLL ---
        userArea = new JTextArea();
        userArea.setEditable(false);
        userArea.setFont(new Font("Monospaced", Font.PLAIN, 14));

        JScrollPane scrollPane = new JScrollPane(userArea);
        scrollPane.setBounds(40, 50, 420, 260);
        add(scrollPane);

        // --- BOTÓN ATRÁS ---
        JButton backButton = new JButton("Atrás");
        backButton.setBounds(180, 310, 120, 35);
        backButton.setBackground(new Color(204, 255, 255));
        backButton.setFocusPainted(false);
        addHoverEffect(backButton);
        backButton.addActionListener(e -> dispose());
        add(backButton);

        // --- CARGAR USUARIOS ---
        loadUsers();
    }
    
    private void addHoverEffect(JButton button) {
            Color normal = button.getBackground();
            Color hover = normal.brighter();
            button.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseEntered(java.awt.event.MouseEvent e) { button.setBackground(hover); }
                public void mouseExited(java.awt.event.MouseEvent e) { button.setBackground(normal); }
            });
        }

        private void loadUsers() {
            try {
                URL url = new URL("https://ioc.ferter.es/api/users");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("Authorization", "Bearer " + token);
                conn.setRequestProperty("Accept", "application/json");

                int code = conn.getResponseCode();
                InputStream responseStream = (code == 200) ? conn.getInputStream() : conn.getErrorStream();
                String response = new String(responseStream.readAllBytes(), StandardCharsets.UTF_8);

                if (code == 200) {
                    
                    JSONObject jsonResponse = new JSONObject(response);
                    JSONArray usersArray = jsonResponse.getJSONArray("users");

                    StringBuilder sb = new StringBuilder();
                    sb.append(String.format("%-20s %-30s\n", "NOMBRE", "EMAIL"));
                    sb.append("---------------------------------------------------\n");

                    for (int i = 0; i < usersArray.length(); i++) {
                        JSONObject user = usersArray.getJSONObject(i);
                        String name = user.getString("name");
                        String email = user.getString("email");
                        sb.append(String.format("%-20s %-30s\n", name, email));
                    }

                    userArea.setText(sb.toString());

                } else {
                    JOptionPane.showMessageDialog(this, "Error al cargar usuarios. Código: " + code + "\n" + response);
                }

            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
            }
        }
    }