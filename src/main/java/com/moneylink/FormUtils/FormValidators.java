package com.moneylink.FormUtils;

import java.awt.Component;

public class FormValidators {
    
    public static boolean isValidEmail(Component component, String email) {
        String emailRegex = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$";
        if (!email.matches(emailRegex)) {
            javax.swing.JOptionPane.showMessageDialog(component, "Por favor, introduce un correo electrónico válido.", "Error de validación", javax.swing.JOptionPane.ERROR_MESSAGE);
            return false;
        }
        return true;
    }

    public static boolean isNullOrEmptyField(Component component, String fieldValue, String fieldName) {
        if (fieldValue == null || fieldValue.trim().isEmpty()) {
            javax.swing.JOptionPane.showMessageDialog(component, "El campo " + fieldName + " no puede estar vacío.", "Error de validación", javax.swing.JOptionPane.ERROR_MESSAGE);
            return true;
        }
        return false;
    }
}
