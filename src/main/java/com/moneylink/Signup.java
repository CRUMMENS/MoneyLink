package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.regex.Pattern;

public class Signup extends JFrame {

    // Campos de texto para nombre, email y contraseña
    private JTextField nameField, emailField;
    private JPasswordField passwordField;


    public Signup() {
        setTitle("MoneyLink - Registro");
        setSize(500, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // Centrar ventana
        getContentPane().setBackground(new Color(0, 204, 204));
        setLayout(null);

        // --- TÍTULO ---
        JLabel title = new JLabel("MONEYLINK", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 36));
        title.setForeground(new Color(228, 228, 106));
        title.setBounds(75, 30, 350, 40);
        add(title);

        // --- SUBTÍTULO ---
        JLabel subtitle = new JLabel("Regístrate", SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        subtitle.setForeground(Color.BLACK);
        subtitle.setBounds(120, 80, 250, 30);
        add(subtitle);

        // --- CAMPOS PARA RELLENAR ---
        JLabel nameLabel = new JLabel("Nombre:");
        nameLabel.setBounds(90, 130, 100, 25);
        add(nameLabel);

        nameField = new JTextField();
        nameField.setBounds(170, 130, 200, 25);
        add(nameField);

        JLabel emailLabel = new JLabel("Email:");
        emailLabel.setBounds(90, 170, 100, 25);
        add(emailLabel);

        emailField = new JTextField();
        emailField.setBounds(170, 170, 200, 25);
        add(emailField);

        JLabel passwordLabel = new JLabel("Password:");
        passwordLabel.setBounds(90, 210, 100, 25);
        add(passwordLabel);

        passwordField = new JPasswordField();
        passwordField.setBounds(170, 210, 200, 25);
        add(passwordField);

        // --- BOTÓN ATRÁS ---
        JButton backButton = new JButton("Atrás");
        backButton.setBounds(90, 280, 100, 35);
        backButton.setBackground(new Color(204, 255, 255));
        addHoverEffect(backButton);
        backButton.addActionListener(e -> {
            new Index().setVisible(true);
            dispose();
        });
        add(backButton);

        // --- BOTÓN REGISTRARSE ---
        JButton signupButton = new JButton("Registrarse");
        signupButton.setBounds(240, 280, 130, 35);
        signupButton.setBackground(new Color(204, 255, 255));
        addHoverEffect(signupButton);
        signupButton.addActionListener(e -> sendSignupRequest());
        add(signupButton);
    }

    private void addHoverEffect(JButton button) {
        Color normal = button.getBackground();
        Color hover = normal.brighter();
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { button.setBackground(hover); }
            @Override public void mouseExited(MouseEvent e) { button.setBackground(normal); }
        });
    }

    // --- VALIDACIÓN DE FORMATO DE EMAIL ---
    private boolean isValidEmail(String email) {
        String emailRegex = "^[\\w.-]+@[\\w.-]+\\.\\w{2,}$";
        return Pattern.matches(emailRegex, email);
    }

    // --- VALIDACIÓN DE CONTRASEÑA ---
    private boolean isValidPassword(String password) {
        // Debe tener mínimo 6 caracteres, 1 mayúscula, 1 número y 1 símbolo
        String passwordRegex = "^(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{6,}$";
        return Pattern.matches(passwordRegex, password);
    }

    // --- ENVIAR REGISTRO ---
    private void sendSignupRequest() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword()).trim();

        // Mensaje de error si hay campos vacios
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Por favor, completa todos los campos.");
            return;
        }

        // Mensaje de error si el email no tiene el formato valido
        if (!isValidEmail(email)) {
            JOptionPane.showMessageDialog(this, "El email no tiene un formato válido.");
            return;
        }

        // Mensaje de error si la contraseña no tiene el formato valido
        if (!isValidPassword(password)) {
            JOptionPane.showMessageDialog(this, "La contraseña debe tener al menos 6 caracteres , \n una mayúscula, un número y un símbolo.");
            return;
        }



        // ENVIO POST AL SERVER
        try {
            URL url = new URL("https://ioc.ferter.es/api/users");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setDoOutput(true);

            // JSON con los datos
            String jsonInput = String.format(
                    "{\"name\":\"%s\", \"email\":\"%s\", \"password\":\"%s\"}",
                    name, email, password
            );

            try (OutputStream os = conn.getOutputStream()) {
                os.write(jsonInput.getBytes(StandardCharsets.UTF_8));
            }

            // Lee respuesta del servidor
            int code = conn.getResponseCode();
            InputStream inputStream = (code == 201 || code == 200) ? conn.getInputStream() : conn.getErrorStream();
            String response = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);

            System.out.println("Código POST: " + code);
            System.out.println("Respuesta servidor: " + response);

            // Control de errores
            String respLower = response.toLowerCase();
            if (respLower.contains("exists") || respLower.contains("duplicate")) {
                JOptionPane.showMessageDialog(this, "El email ya está registrado. Usa otro diferente.");
                return;
            }
            if (respLower.contains("invalid")) {
                JOptionPane.showMessageDialog(this, "Email o contraseña no válidos.");
                return;
            }

            // REGISTROS EXITOSOS
            if (code == 201 || code == 200) {                
                JOptionPane.showMessageDialog(this, "Registro exitoso");
                dispose();
                new Login().setVisible(true);
            } else {
                // Otros errores del servidor
                JOptionPane.showMessageDialog(this, "Error al registrar (Código: " + code + ")\n" + response);
            }

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error: " + ex.getMessage());
        }
    }

    // MAIN: ejecuta la ventana
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Signup().setVisible(true));
    }
}
