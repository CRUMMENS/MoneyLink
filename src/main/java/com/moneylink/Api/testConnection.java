package com.moneylink.api;

import java.net.HttpURLConnection;
import java.net.URL;

public class testConnection {
    public static void main(String[] args) {
        try {
            URL url = new URL("https://ioc.ferter.es/api/users");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            System.out.println("Connection HTTP Code: " + code);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
