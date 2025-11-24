package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class Login extends JFrame {

    private JTextField emailField;
    private JPasswordField passwordField;

    public Login() {

        setTitle("MoneyLink - Login");
        setSize(500, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(0, 204, 204));

        // --- TÍTULO PRINCIPAL ---
        JLabel title = new JLabel("MONEYLINK", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 36));
        title.setForeground(new Color(228, 228, 106));
        title.setBounds(50, 30, 350, 50);
        add(title);

        // --- SUBTÍTULO ---
        JLabel subtitle = new JLabel("Inicia sesión", SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        subtitle.setForeground(Color.BLACK);
        subtitle.setBounds(100, 90, 250, 30);
        add(subtitle);

        // --- EMAIL ---
        JLabel emailLabel = new JLabel("Email:");
        emailLabel.setBounds(50, 140, 80, 25);
        add(emailLabel);
        emailField = new JTextField();
        emailField.setBounds(150, 140, 250, 25);
        add(emailField);

        // --- PASSWORD ---
        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setBounds(50, 180, 80, 25);
        add(passwordLabel);
        passwordField = new JPasswordField();
        passwordField.setBounds(150, 180, 250, 25);
        add(passwordField);

        // --- BOTÓN ATRÁS ---
        JButton backButton = new JButton("Atrás");
        backButton.setBounds(50, 250, 120, 40);
        backButton.setBackground(new Color(204, 255, 255));
        backButton.setFocusPainted(false);
        addHoverEffect(backButton);
        backButton.addActionListener(e -> {
            // Se asume que existe la clase Index
            new Index().setVisible(true);
            dispose();
        });
        add(backButton);

        // --- BOTÓN LOGIN ---
        JButton loginButton = new JButton("Iniciar sesión");
        loginButton.setBounds(250, 250, 150, 40);
        loginButton.setBackground(new Color(204, 255, 255));
        loginButton.setFocusPainted(false);
        addHoverEffect(loginButton);
        loginButton.addActionListener(e -> sendLoginRequest());
        add(loginButton);
    }

    private void addHoverEffect(JButton button) {
        Color normal = button.getBackground();
        Color hover = normal.brighter();
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { button.setBackground(hover); }
            @Override public void mouseExited(MouseEvent e) { button.setBackground(normal); }
        });
    }

    // --- VALIDACIONES + PETICIÓN AL SERVIDOR ---
    private void sendLoginRequest() {
        String email = emailField.getText();
        String password = new String(passwordField.getPassword());

        //Comprueba si hay campos vacíos
        if (email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Por favor, completa todos los campos.");
            return;
        }

        // Validación de email
        if (!email.contains("@") || !email.contains(".")) {
            JOptionPane.showMessageDialog(this, "Email no válido.");
            return;
        }

        try {
            //Conexión HTTP POST
            URL url = new URL("https://ioc.ferter.es/api/users/login");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept", "application/json");
            conn.setDoOutput(true);

            //  JSON que enviamos a server
            String jsonInput = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonInput.getBytes(StandardCharsets.UTF_8));
            }

            // Código de respuesta del servidor
            int code = conn.getResponseCode();

            if (code == 200) {

                String response = readStream(conn.getInputStream());

                // Extraer token y nombre
                String token = extractValue(response, "token");
                String name = extractValue(response, "name");
                if (name == null) name = "Usuario";
                
                String userIdStr = extractValue(response, "id");
                int userId = -1; // Valor predeterminado para manejo de errores
                
                if (userIdStr != null) {
                    try {
                        userId = Integer.parseInt(userIdStr);
                    } catch (NumberFormatException e) {
                        System.err.println("Error al parsear el ID de usuario: " + userIdStr);
                    }
                }
                
                if (token == null || token.isEmpty() || userId == -1) {
                    JOptionPane.showMessageDialog(this, "Error " + code + " : respuesta inválida del servidor (falta token o ID).");
                    return;
                }

                // Comprobar rol
                boolean isAdmin = response.contains("\"role\":\"admin\"");

                JOptionPane.showMessageDialog(this, "Login exitoso. Bienvenido " + (isAdmin ? "Administrador" : name));

                dispose();

                // --- Variables finales para lambdas ---
                final String finalToken = token;
                final String finalName = name;
                final int finalUserId = userId;

                if (isAdmin) {
                    //Si es admin: pasa el token y el userId
                    SwingUtilities.invokeLater(() -> new HomeAdmin(finalToken, finalUserId).setVisible(true));
                } else {
                    // Si es user: pasa el nombre, el token y el userId
                    SwingUtilities.invokeLater(() -> new HomeUser(finalName, finalToken, finalUserId).setVisible(true));
                }

            } else if (code == 401) {
                JOptionPane.showMessageDialog(this, "Email o contraseña incorrectos.");
            } else if (code == 404) {
                JOptionPane.showMessageDialog(this, "Usuario no encontrado.");
            } else if (code >= 500) {
                JOptionPane.showMessageDialog(this, "Error " + code + " en el servidor. Inténtalo más tarde.");
            } else {
                JOptionPane.showMessageDialog(this, "Error " + code + ": No se pudo iniciar sesión.");
            }

            conn.disconnect();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Excepción: " + ex.getMessage());
        }
    }

    // --- MÉTODO PARA LEER RESPUESTA DEL SERVIDOR ---
    private String readStream(InputStream stream) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        return response.toString();
    }

    private String extractValue(String json, String key) {
        // Primero busca la clave como una cadena (rodeada de comillas), útil para token y name.
        String pattern = "\"" + key + "\":\"";
        int start = json.indexOf(pattern);
        if (start != -1) {
            start += pattern.length();
            int end = json.indexOf("\"", start);
            if (end != -1) return json.substring(start, end);
        }
        
        // Si no se encontró como cadena, busca la clave como un número (sin comillas), útil para id.
        pattern = "\"" + key + "\":";
        start = json.indexOf(pattern);
        if (start != -1) {
            start += pattern.length();
            int end = json.indexOf(",", start); // El valor numérico termina en una coma o }
            if (end == -1) end = json.indexOf("}", start); 
            if (end != -1) return json.substring(start, end).trim(); // Elimina espacios en blanco
        }
        
        return null;
    }

    // MAIN: ejecuta la ventana
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Login().setVisible(true));
    }
}