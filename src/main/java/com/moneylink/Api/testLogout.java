package com.moneylink.api;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

public class testLogout {
    public static void main(String[] args) {
        String token = "aquí_tu_token";

        try {
            URL url = new URL("https://ioc.ferter.es/api/users/logout");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("Accept", "application/json");
            conn.setDoOutput(true);

            int code = conn.getResponseCode();
            System.out.println("Logout HTTP Code: " + code);

            Scanner sc = new Scanner(conn.getInputStream());
            sc.useDelimiter("\\A");
            String response = sc.hasNext() ? sc.next() : "";
            System.out.println("Response: " + response);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
