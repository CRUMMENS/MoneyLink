package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import org.json.*;

public class Members extends JFrame {

    private String token;
    private JPanel mainPanel;
    private JScrollPane scrollPane;

    public Members(String token) {
        this.token = token;

        // --- CONFIGURACIÓN DE LA VENTANA ---
        setTitle("Miembros");
        setSize(500, 600);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(0, 204, 204)); 
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // --- TÍTULO ---
        JLabel titleLabel = new JLabel("Miembros de mis salas", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        titleLabel.setForeground(new Color(228, 228, 106));
        titleLabel.setBounds(50, 10, 400, 40);
        add(titleLabel);

        // --- PANEL PRINCIPAL CON SCROLL ---
        mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(new Color(0, 204, 204)); 
        scrollPane = new JScrollPane(mainPanel);
        scrollPane.setBounds(20, 60, 450, 450);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane);

        // --- BOTÓN ATRÁS ---
        JButton backButton = new JButton("Atrás");
        backButton.setBounds(200, 520, 100, 30);
        styleButtonRed(backButton);
        backButton.addActionListener(e -> dispose());
        add(backButton);

        // --- CARGAR SALAS ---
        loadSalas();
    }

    
    // --- ESTILO BOTÓN ATRÁS  ---
    private void styleButtonRed(JButton button) {
        button.setBackground(new Color(255, 204, 204));
        button.setFocusPainted(false);
        Color normal = button.getBackground();
        Color hover = normal.brighter();
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) { button.setBackground(hover); }
            public void mouseExited(java.awt.event.MouseEvent evt) { button.setBackground(normal); }
        });
    }

    // --- ESTILO BOTÓN EDITAR ---
    private void styleButtonBlue(JButton button) {
        button.setBackground(new Color(204, 229, 255)); 
        button.setFocusPainted(false);
        Color normal = button.getBackground();
        Color hover = normal.brighter();
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) { button.setBackground(hover); }
            public void mouseExited(java.awt.event.MouseEvent evt) { button.setBackground(normal); }
        });
    }

    // --- ESTILO BOTÓN INVITAR ---
    private void styleButtonGreen(JButton button) {
        button.setBackground(new Color(204, 255, 204)); 
        button.setFocusPainted(false);
        Color normal = button.getBackground();
        Color hover = normal.brighter();
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent evt) { button.setBackground(hover); }
            public void mouseExited(java.awt.event.MouseEvent evt) { button.setBackground(normal); }
        });
    }

    
    
    // -------------------- CARGAR SALAS --------------------
    public void loadSalas() {
        mainPanel.removeAll();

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
                    int salaId = sala.getInt("sala_id");
                    String salaName = sala.getString("sala_name");
                    String userRole = sala.optString("role_name", "USER");

                    // --- PANEL DE CADA SALA ---
                    JPanel salaPanel = new JPanel();
                    salaPanel.setLayout(null);
                    salaPanel.setPreferredSize(new Dimension(430, 150));
                    salaPanel.setBackground(new Color(204, 255, 255));
                    salaPanel.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(Color.GRAY, 1),
                            BorderFactory.createEmptyBorder(10, 10, 10, 10)
                    ));

                    // --- NOMBRE SALA + ROL ---
                    JLabel nameLabel = new JLabel(salaName + " (" + userRole + ")");
                    nameLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
                    nameLabel.setBounds(10, 10, 250, 25);
                    salaPanel.add(nameLabel);

                    // --- BOTONES EDITAR Y INVITAR (solo admin) ---
                    JButton editButton = new JButton("Editar");
                    editButton.setBounds(250, 10, 75, 25);
                    styleButtonBlue(editButton);

                    JButton inviteButton = new JButton("Invitar");
                    inviteButton.setBounds(330, 10, 75, 25);
                    styleButtonGreen(inviteButton);

                    if (userRole.equalsIgnoreCase("Admin")) {
                        salaPanel.add(editButton);
                        salaPanel.add(inviteButton);
                    }

                    // --- PANEL PARA MIEMBROS ---
                    JPanel membersPanel = new JPanel();
                    membersPanel.setLayout(new BoxLayout(membersPanel, BoxLayout.Y_AXIS));
                    membersPanel.setBounds(10, 45, 410, 80);
                    membersPanel.setBackground(new Color(240, 240, 240));

                    JSONArray membersArray = sala.optJSONArray("otros_usuarios_sala");
                    if (membersArray != null && membersArray.length() > 0) {
                        for (int j = 0; j < membersArray.length(); j++) {
                            JSONObject memberObj = membersArray.getJSONObject(j);
                            String mName = memberObj.optString("name", "");
                            String mRole = memberObj.optString("sala_role", "user");

                            JLabel memberLabel = new JLabel(mName + " (" + mRole + ")", SwingConstants.CENTER);
                            memberLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                            memberLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                            membersPanel.add(memberLabel);
                        }
                    } else {
                        JLabel memberLabel = new JLabel("No hay miembros", SwingConstants.CENTER);
                        memberLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
                        memberLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                        membersPanel.add(memberLabel);
                    }

                    salaPanel.add(membersPanel);

                    // --- ACCIONES BOTONES ---
                    final int fSalaId = salaId;
                    editButton.addActionListener(e -> {
                        EditMembers editWindow = new EditMembers(token, fSalaId, salaName, this);
                        editWindow.addWindowListener(new WindowAdapter() {
                            @Override
                            public void windowClosed(WindowEvent e) {
                                loadSalas(); // refresca automáticamente al cerrar
                            }
                        });
                        editWindow.setVisible(true);
                    });

                    inviteButton.addActionListener(e ->
                        new InviteMember(token, fSalaId, salaName).setVisible(true)
                    );

                    // --- MÁRGEN ENTRE BLOQUES DE SALA ---
                    JPanel wrapperPanel = new JPanel();
                    wrapperPanel.setLayout(new BorderLayout());
                    wrapperPanel.setBackground(new Color(0, 204, 204)); 
                    wrapperPanel.add(salaPanel, BorderLayout.CENTER);
                    wrapperPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0)); 

                    mainPanel.add(wrapperPanel);
                }

            } else {
                JLabel noSalas = new JLabel("No se pudieron obtener las salas", SwingConstants.CENTER);
                mainPanel.add(noSalas);
            }

        } catch (Exception e) {
            e.printStackTrace();
            JLabel errorLabel = new JLabel("Error al obtener las salas", SwingConstants.CENTER);
            mainPanel.add(errorLabel);
        }

        mainPanel.revalidate();
        mainPanel.repaint();
    }
}
