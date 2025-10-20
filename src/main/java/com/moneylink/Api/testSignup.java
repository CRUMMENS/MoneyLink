package com.moneylink.api;

import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import org.json.JSONObject;

public class testSignup {
    public static void main(String[] args) {
        try {
            URL url = new URL("https://ioc.ferter.es/api/users");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            JSONObject json = new JSONObject();
            json.put("name", "CarmenTest");
            json.put("email", "carmen5@example.com");
            json.put("password", "12345678C!");

            try (OutputStream os = conn.getOutputStream()) {
                os.write(json.toString().getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            System.out.println("Signup HTTP Code: " + code);

            Scanner sc = new Scanner(conn.getInputStream());
            sc.useDelimiter("\\A");
            String response = sc.hasNext() ? sc.next() : "";
            System.out.println("Response: " + response);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
