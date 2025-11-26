package com.moneylink;

import javax.swing.*;

import com.moneylink.ApiService.ApiResponse;
import com.moneylink.ApiService.ApiService;
import com.moneylink.AppState.AppState;
import com.moneylink.WindowUtils.WindowUtils;
import com.moneylink.models.SalaInfo;

import org.json.*;

public class UserTest extends JFrame {

    // Lista global para guardar la info (id y balance)
    private java.util.List<SalaInfo> salasInfo = new java.util.ArrayList<>();

    public UserTest() {
        // --- CONFIGURACIÓN DEL FRAME ---
        WindowUtils.setupFrame(this, "MoneyLink - User Test");

        // Text area para mostrar la info
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 16));
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setBounds(20, 20, 340, 220);
        setLayout(null);
        add(scrollPane);

        // Cargar datos de las salas y mostrar id + balance
        try {
            ApiResponse response = ApiService.sendGetRequest("salas/me", AppState.getInstance().getToken());
            
            // Manejar códigos no 200
            if (response.getCode() != 200) {
                ApiService.handleNot200Response(this, response.getCode());
                return;
            }

            // Procesar la respuesta
            JSONObject data = response.getData();
            JSONArray salas = data.optJSONArray("salas");

            // Mostrar id y balance de cada sala
            StringBuilder sb = new StringBuilder();
            if (salas != null) {
                // Iterar sobre las salas, multiples peticiones a la api para obtener balance
                for (int i = 0; i < salas.length(); i++) {
                    JSONObject sala = salas.getJSONObject(i);
                    int salaId = sala.optInt("sala_id", -1);
                    // Obtener balance de la sala
                    ApiResponse salaResponse = ApiService.sendGetRequest("salas/" + salaId + "/objetivo",
                            AppState.getInstance().getToken());
                    if (salaResponse.getCode() != 200) {
                        ApiService.handleNot200Response(this, salaResponse.getCode());
                        continue;
                    }
                    JSONObject salaData = salaResponse.getData().optJSONObject("sala");
                    double balance = salaData != null ? salaData.optDouble("balance", 0) : 0;
                    sb.append("Sala ID: ").append(salaId).append(" - Balance: ").append(balance).append("\n");
                }
            }
            textArea.setText(sb.toString());
        } catch (Exception e) {
            textArea.setText("Error al cargar datos: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new UserTest().setVisible(true));
    }
}
