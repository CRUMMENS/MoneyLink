package com.moneylink.models;

public class SalaInfo {
    private int salaId;
    private int ocupantes;
    private int balance;
    // Puedes añadir más campos según lo necesites

    public SalaInfo(int salaId) {
        this.salaId = salaId;           
    }

    public int getSalaId() {
        return salaId;
    }

    public int getOcupantes() {
        return ocupantes;
    }

    public void setSalaId(int salaId) {
        this.salaId = salaId;
    }

    public void setOcupantes(int ocupantes) {
        this.ocupantes = ocupantes;
    }

    public int getBalance() {
        return balance;
    }

    public void setBalance(int balance) {
        this.balance = balance;
    }
}
