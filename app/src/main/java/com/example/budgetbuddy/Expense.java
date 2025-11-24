package com.example.budgetbuddy;

public class Expense {
    public static final String TYPE_INCOME = "income";
    public static final String TYPE_EXPENSE = "expense";

    private String id;
    private String title;
    private String category;
    private double amount;
    private String date;
    private String notes;
    private String type;
    private String account;

    public Expense() {
    }

    public Expense(String id, String title, String category, double amount, String date, String notes, String type, String account) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.amount = amount;
        this.date = date;
        this.notes = notes;
        this.type = type;
        this.account = account;
    }

    public Expense(String id, String title, String category, double amount, String date, String notes) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.amount = amount;
        this.date = date;
        this.notes = notes;
        this.type = TYPE_EXPENSE;
        this.account = "Cash";
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getType() {
        return type != null ? type : TYPE_EXPENSE;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getAccount() {
        return account != null ? account : "Cash";
    }

    public void setAccount(String account) {
        this.account = account;
    }
}