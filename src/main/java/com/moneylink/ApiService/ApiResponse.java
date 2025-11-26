package com.moneylink.ApiService;

import org.json.JSONObject;

// Clase para manejar las respuestas de la API
// Solo contiene el código de estado y el cuerpo JSON
public class ApiResponse {
    private int code;
    private JSONObject data;

    public ApiResponse(int code, JSONObject data) {
        this.code = code;
        this.data = data;
    }

    public int getCode() {
        return code;
    }

    public JSONObject getData() {
        return data;
    }
}
