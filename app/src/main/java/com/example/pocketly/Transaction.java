package com.example.pocketly;

public class Transaction {
    public static final String TYPE_EXPENSE = "expense";
    public static final String TYPE_INCOME = "income";

    public int id = -1;
    public int userId;
    public int walletId;
    public int categoryId;
    public long amount;
    public String type = TYPE_EXPENSE;
    public String date;
    public String note;
    public String imagePath;

    public String categoryName;
    public String categoryIcon;
    public String categoryColor;
    public String walletName;

    public boolean isIncome() {
        return TYPE_INCOME.equals(type);
    }

    public long signedAmount() {
        return isIncome() ? amount : -amount;
    }
}
