package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class HomeUser extends JFrame {

    private String name;
    private String token; 
    
    public HomeUser(String name, String token) {
        this.name = name;
        this.token = token;
        initUI();
        
        }

    // Método de inicialización de la interfaz
    private void initUI() {

        setTitle("MoneyLink - Home User");
        setSize(500, 500);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        getContentPane().setBackground(new Color(0, 204, 204)); // turquesa
        setLayout(null);

        // --- SALUDO PERSONALIZADO ---
        JLabel welcomeLabel = new JLabel("Saludos, " + name, SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 25));
        welcomeLabel.setForeground(new Color(228, 228, 106)); 
        welcomeLabel.setBounds(50, 30, 400, 40);
        add(welcomeLabel);

        // --- BOTONES FUNCIONALES ---
        JButton financesButton = createButton("Finanzas", 50, 100);
        JButton statsButton = createButton("Estadísticas", 270, 100);
        JButton membersButton = createButton("Miembros", 50, 170);
        JButton goalsButton = createButton("Objetivos", 270, 170);
        JButton settingsButton = createButton("Configuración", 50, 240);
        JButton ExtraButton = createButton("Extras", 270, 240);
        
        add(financesButton);
        add(statsButton);
        add(membersButton);
        add(goalsButton);
        add(settingsButton);
        add(ExtraButton);

        // --- BOTÓN DE LOGOUT ---
        JButton logoutButton = new JButton("Cerrar sesión");
        logoutButton.setBounds(170, 350, 150, 35);
        logoutButton.setBackground(new Color(255, 204, 204)); 
        logoutButton.setFocusPainted(false);
        logoutButton.addActionListener(e -> {
            int option = JOptionPane.showConfirmDialog(this,
                    "¿Seguro que deseas cerrar sesión?",
                    "Confirmar logout",
                    JOptionPane.YES_NO_OPTION);
            if (option == JOptionPane.YES_OPTION) {
                dispose();
                new Index().setVisible(true);
            }
        });
        add(logoutButton);
    }

    // Método para crear botones uniformes con efecto hover
    private JButton createButton(String text, int x, int y) {
        JButton button = new JButton(text);
        button.setBounds(x, y, 150, 50);
        button.setBackground(new Color(204, 255, 255)); 
        button.setFocusPainted(false);
        button.setBorderPainted(false);

        // Efecto hover
        Color normal = button.getBackground();
        Color hover = normal.brighter();
        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                button.setBackground(hover);
            }
            public void mouseExited(MouseEvent e) {
                button.setBackground(normal);
            }
        });

        return button;
    }

    // MAIN para probar la ventana directamente (sin logearse)
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new HomeUser("Usuario de prueba", "token123").setVisible(true));
    }
}
