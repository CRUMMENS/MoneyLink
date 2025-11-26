package com.moneylink.AppState;

public class AppState {
    private static AppState instance;

    private String token;
    private String userId;
    private String userName;
    private String email;
    private String rol;
    // Puedes añadir más campos según lo necesites

    private AppState() {}

    public static AppState getInstance() {
        if (instance == null) {
            instance = new AppState();
        }
        return instance;
    }

    public String getToken() {
        return token;
    }
    public void setToken(String token) {
        this.token = token;
    }

    public String getUserId() {
        return userId;
    }
    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }
    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }

    public String getRol() {
        return rol;
    }
    public void setRol(String rol) {
        this.rol = rol;
    }

    public boolean isAdmin() {
        return "admin".equals(this.rol);
    }

    public void printAllState() {
        System.out.println("Token: " + token);
        System.out.println("UserID: " + userId);
        System.out.println("UserName: " + userName);
        System.out.println("Email: " + email);
        System.out.println("Rol: " + rol);
    }
}
