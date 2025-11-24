package com.example.budgetbuddy;

public class Budget {
    private String id;
    private String category;
    private double amount;
    private double spent;

    // Required empty constructor for Firebase
    public Budget() {
    }

    public Budget(String id, String category, double amount, double spent) {
        this.id = id;
        this.category = category;
        this.amount = amount;
        this.spent = spent;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public double getSpent() {
        return spent;
    }

    public void setSpent(double spent) {
        this.spent = spent;
    }

    public double getRemaining() {
        return amount - spent;
    }

    public int getPercentage() {
        if (amount == 0) return 0;
        return (int) ((spent / amount) * 100);
    }

    public boolean isOverBudget() {
        return spent > amount;
    }
}