package com.example.pocketly;

public class PlanExpense {
    public int id = -1;
    public int userId;
    public String date;
    public String name;
    public long amount;

    public int getDay() {
        return Integer.parseInt(date.substring(8, 10));
    }
}
