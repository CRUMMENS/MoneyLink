package com.moneylink;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class Index extends JFrame {

    public Index() {        

        // Configuración de la ventana
        setTitle("MoneyLink - Index");
        setSize(500, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(null);
        getContentPane().setBackground(new Color(0, 204, 204)); 

        // --- TÍTULO ---
        JLabel title = new JLabel("MONEYLINK", SwingConstants.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 36));
        title.setForeground(new Color(228, 228, 106));
        title.setBounds(75, 50, 350, 50);
        add(title);

        // --- SUBTÍTULO ---
        JLabel subtitle = new JLabel("Tu gestor de gastos", SwingConstants.CENTER);
        subtitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        subtitle.setForeground(Color.BLACK);
        subtitle.setBounds(125, 110, 250, 30);
        add(subtitle);

        // --- BOTÓN REGISTRARSE ---
        JButton btnSignup = new JButton("Regístrate");
        btnSignup.setBounds(120, 200, 110, 40);
        btnSignup.setBackground(new Color(204, 255, 255));
        btnSignup.setFocusPainted(false);
        addHoverEffect(btnSignup); 
        add(btnSignup);

        // --- BOTÓN INICIAR SESIÓN ---
        JButton btnLogin = new JButton("Inicia sesión");
        btnLogin.setBounds(250, 200, 120, 40);
        btnLogin.setBackground(new Color(204, 255, 255));
        btnLogin.setFocusPainted(false);
        addHoverEffect(btnLogin);
        add(btnLogin);

        btnSignup.addActionListener(e -> {
            new Signup().setVisible(true); // Envia a Signup
            dispose(); // cierra Index
        });

        btnLogin.addActionListener(e -> {
            new Login().setVisible(true); // Envia a Login
            dispose(); // cierra Index
        });
    }

    private void addHoverEffect(JButton button) {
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
        SwingUtilities.invokeLater(() -> new Index().setVisible(true));
    }
}
