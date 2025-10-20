package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class HomeAdmin extends JFrame {
    
     private String token;

    public HomeAdmin(String token) {
        this.token = token;

        setTitle("MoneyLink - Panel Admin");
        setSize(500, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(0, 204, 204));

        // --- SALUDO PERSONALIZADO ---
        JLabel welcomeLabel = new JLabel("Saludos,Admin " , SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("Segoe UI", Font.BOLD, 25));
        welcomeLabel.setForeground(new Color(228, 228, 106)); 
        welcomeLabel.setBounds(50, 30, 400, 40);
        add(welcomeLabel);

        // --- BOTON USUARIOS ---
        JButton userButton = new JButton("Usuarios");
        userButton.setBounds(170, 100, 150, 35);
        styleButton(userButton);
        userButton.addActionListener(e -> {
            new UserList(token).setVisible(true);
        });
        add(userButton);

        // --- BOTON CONFIGURACIÓN ---
        JButton statsButton = new JButton("Configuración");
        statsButton.setBounds(170, 150, 150, 35);
        styleButton(statsButton);
        add(statsButton);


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

    private void styleButton(JButton button) {
        button.setBackground(new Color(204, 255, 255));
        button.setFocusPainted(false);
        Color normal = button.getBackground();
        Color hover = normal.brighter();
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(hover);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(normal);
            }
        });
    }

    // MAIN: ejecuta la ventana
    public static void main(String[] args) {
        new HomeAdmin("Admin").setVisible(true);
    }

}
