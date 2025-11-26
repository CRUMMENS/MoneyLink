package com.moneylink.FormUtils;

import javax.swing.*;
import java.awt.*;

public class FormUtils {
    /**
     * Crea y añade un JButton personalizado al contenedor.
     * 
     * @param parent      El contenedor (JFrame, JPanel, etc.)
     * @param text        El texto del botón
     * @param x           posición x
     * @param y           posición y
     * @param width       ancho del botón
     * @param height      alto del botón
     * @param bgColor     color de fondo
     * @param listener    ActionListener personalizado
     * @param hoverEffect Si es true, aplica efecto hover (más claro)
     * @return El JButton creado
     */
    public static JButton createButton(Container parent, String text, int x, int y, int width, int height,
            Color bgColor, java.awt.event.ActionListener listener, boolean hoverEffect) {
        JButton button = new JButton(text);
        button.setBounds(x, y, width, height);
        button.setBackground(bgColor);
        button.setFocusPainted(false);
        if (hoverEffect) {
            Color normal = button.getBackground();
            Color hover = normal.brighter();
            button.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    button.setBackground(hover);
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    button.setBackground(normal);
                }
            });
        }
        button.addActionListener(listener);
        parent.add(button);
        return button;
    }

    // Versiones adicionales de createButton con valores de tamaño y color por defecto
    public static JButton createButton(Container parent, String text, int x, int y,
            java.awt.event.ActionListener listener) {
        return createButton(parent, text, x, y, 120, 40, new Color(204, 255, 255), listener, true);
    }   
    

    /**
     * Añade un JLabel y un campo de texto (JTextField o JPasswordField) al
     * contenedor.
     * 
     * @param parent    El contenedor (JFrame, JPanel, etc.)
     * @param labelText El texto del JLabel
     * @param tipo      "text" para JTextField, "password" para JPasswordField
     * @param x         posición x
     * @param y         posición y
     * @param width     ancho del campo
     * @param height    alto del campo
     * @return El campo creado (JTextField o JPasswordField)
     */
    public static JComponent createFormField(Container parent, String labelText, String tipo, int x, int y, int width,
            int height) {
        JLabel label = new JLabel(labelText);
        label.setBounds(x, y, 80, 25);
        parent.add(label);

        JComponent field;
        if ("password".equalsIgnoreCase(tipo)) {
            field = new JPasswordField();
        } else {
            field = new JTextField();
        }
        field.setBounds(x + 100, y, width, height);
        parent.add(field);

        // Ojo! Devuelve un compoentnte genérico, hay que castear al usarlo
        return field;
    }

    // Versiones adicionales de createFormField con valores de tamaño por defecto
    public static JComponent createFormField(Container parent, String labelText, String tipo, int x, int y) {
        return createFormField(parent, labelText, tipo, x, y, 250, 25);
    }
}
