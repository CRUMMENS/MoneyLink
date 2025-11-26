package com.moneylink.ApiService;

import java.awt.Component;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.swing.JOptionPane;

public class ApiService {
    /**
     * Realiza una petición POST con cabeceras estándar y opcionalmente un token.
     * Devuelve la respuesta JSON del servidor como String.
     * PUedes usar esta función para cualquier endpoint POST de la API.
     * 
     * @param urlString URL destino
     * @param jsonBody  Cuerpo JSON
     * @param token     Token de autenticación (puede ser null)
     * @return Respuesta JSON del servidor como String
     * @throws Exception en caso de error de conexión
     */
    public static ApiResponse sendPostRequest(String endString, String jsonBody, String token) throws Exception {
        // Construir la URL completa
        URI uri = new URI(ApiConstants.BASE_URL + endString);
        URL url = uri.toURL();

        // Realizar la petición
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        // Añadir token si se proporciona
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }
        conn.setDoOutput(true);
        // Enviar el cuerpo JSON
        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }

        // Leer la respuesta
        int code = conn.getResponseCode();
        StringBuilder response = new StringBuilder();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(
                        code >= 400 ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            // Leer la respuesta
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        // Devolver la respuesta como clase ApiResponse
        org.json.JSONObject json = new org.json.JSONObject(response.toString());
        return new ApiResponse(code, json);
    }

    // GET
    public static ApiResponse sendGetRequest(String endString, String token) throws Exception {
        // Construir la URL completa
        URI uri = new URI(ApiConstants.BASE_URL + endString);
        URL url = uri.toURL();

        // Realizar la petición
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        // Añadir token si se proporciona
        if (token != null && !token.isEmpty()) {
            conn.setRequestProperty("Authorization", "Bearer " + token);
        }
        conn.setDoOutput(true);

        // Leer la respuesta
        int code = conn.getResponseCode();
        StringBuilder response = new StringBuilder();
        try (java.io.BufferedReader reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(
                        code >= 400 ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            // Leer la respuesta
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        // Devolver la respuesta como clase ApiResponse
        org.json.JSONObject json = new org.json.JSONObject(response.toString());
        return new ApiResponse(code, json);
    }

    public static void handleNot200Response(Component parent, int code) throws Exception {
        String message;
        switch (code) {
            case 401:
                message = "No autorizado (401). Por favor, inicia sesión de nuevo.";
                break;
            case 404:
                message = "Recurso no encontrado (404).";
                break;
            case 500:
                message = "Error interno del servidor (500). Inténtalo más tarde.";
                break;
            default:
                message = "Error inesperado: " + code;
        }
        JOptionPane.showMessageDialog(parent, message, "Error", JOptionPane.ERROR_MESSAGE);
        throw new Exception(message);
    }
}
