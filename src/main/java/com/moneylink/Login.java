package com.moneylink;

import com.moneylink.ApiService.ApiResponse;
import com.moneylink.ApiService.ApiService;
import com.moneylink.AppState.AppState;
import com.moneylink.FormUtils.FormUtils;
import com.moneylink.FormUtils.FormValidators;
import com.moneylink.WindowUtils.WindowUtils;
import java.awt.*;
import java.awt.event.*;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer.Form;

import javax.swing.*;

import org.json.JSONObject;

public class Login extends JFrame {

  private JTextField emailField;
  private JPasswordField passwordField;
  private AppState appState;

  public Login() {
    // --- CONFIGURACIÓN DEL FRAME ---
    WindowUtils.setupFrame(this, "MoneyLink - Login");

    // --- TÍTULO PRINCIPAL ---
    WindowUtils.addMainTitle(this);

    // --- SUBTÍTULO ---
    WindowUtils.addSubtitle(this, "Inicia sesión");

    // --- EMAIL ---
    emailField = (JTextField) FormUtils.createFormField(this, "Email:", "text", 50, 140);
    // --- PASSWORD ---
    passwordField = (JPasswordField) FormUtils.createFormField(this, "Password:", "password", 50, 180);

    // --- BOTÓN ATRÁS ---
    JButton backButton = FormUtils.createButton(this, "Atrás", 50, 250, this::backButtonActionPerformed);

    // --- BOTÓN LOGIN ---
    JButton loginButton = FormUtils.createButton(this, "Iniciar sesión", 250, 250, this::loginButtonActionPerformed);

  }

  // --- ACCIONES DE LOS BOTONES ---
  private void backButtonActionPerformed(ActionEvent e) {
    new Index().setVisible(true);
    dispose();
  }

  private void loginButtonActionPerformed(ActionEvent e) {
    FormValidators.isValidEmail(this, emailField.getText());
    FormValidators.isNullOrEmptyField(this, new String(passwordField.getPassword()), "Password");
    sendLoginRequest();
  }

  // PETICIÓN AL SERVIDOR ---

  private void sendLoginRequest() {
    // Obtiene los valores de los campos
    String email = emailField.getText();
    String password = new String(passwordField.getPassword());

    try {

      // Monto el json body con email y password
      JSONObject json = new JSONObject();
      json.put("email", email);
      json.put("password", password);
      String jsonBody = json.toString();

      // enviamos POST
      ApiResponse response = ApiService.sendPostRequest("users/login", jsonBody, null);

      // Código de respuesta del servidor
      int code = response.getCode();

      if (code != 200) {
        ApiService.handleNot200Response(this, code);
        return;
      }

      // Si codigo de 200 guaradmos token y nombre en el state de la App
      JSONObject responseData = response.getData();      
      // Extraer token, id y nombre
      JSONObject userObj = responseData.optJSONObject("user");
      String token = responseData.optString("token", null);
      String userId = userObj != null ? userObj.optString("id", null) : null;
      String userName = userObj != null ? userObj.optString("name", null) : null;
      String userRol = userObj != null ? userObj.optString("role", null) : null;
      String userEmail = userObj != null ? userObj.optString("email", null) : null;

      // Guardamos en el state de la app
      appState = AppState.getInstance();
      appState.setToken(token);
      appState.setUserName(userName);
      appState.setEmail(userEmail);
      appState.setUserId(userId);
      appState.setRol(userRol);

      if (appState.isAdmin()) {
        // Abre la ventana de admin
        SwingUtilities.invokeLater(() -> new HomeAdmin().setVisible(true));
      } else {
        // Abre la ventana de usuario
        SwingUtilities.invokeLater(() -> new UserTest().setVisible(true));
      }

      // Cierra la ventana de login
      dispose();

    } catch (Exception ex) {
      JOptionPane.showMessageDialog(this, "Excepción: " + ex.getMessage());
    }
  }

  // MAIN: ejecuta la ventana
  public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> new Login().setVisible(true));
  }
}
