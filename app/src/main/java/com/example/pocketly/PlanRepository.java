package com.example.pocketly;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class PlanRepository {
    public static final long DEFAULT_LIMIT = 10_000_000L;
    private static final long SAMPLE_AMOUNT = 1_000_000L;

    private final Context context;

    public PlanRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public static String nextMonth() {
        return BudgetRepository.shiftMonth(BudgetRepository.currentMonth(), 1);
    }

    public static String dateOf(String month, int day) {
        return String.format(Locale.US, "%s-%02d", month, day);
    }

    public static Calendar firstDayOf(String month) {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(Integer.parseInt(month.substring(0, 4)),
                Integer.parseInt(month.substring(5, 7)) - 1, 1);
        return cal;
    }

    public void seedSampleIfFirstTime(int userId, String month) {
        if (userId <= 0) return;
        SQLiteDatabase db = DatabaseHelper.open(context);
        db.beginTransaction();
        try {
            if (!hasAnyPlan(db, userId)) {
                PlanExpense sample = new PlanExpense();
                sample.userId = userId;
                sample.date = dateOf(month, firstSunday(month));
                sample.name = context.getString(R.string.plan_sample_name);
                sample.amount = SAMPLE_AMOUNT;
                insertExpense(sample);
                saveLimit(userId, month, DEFAULT_LIMIT);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private static int firstSunday(String month) {
        Calendar cal = firstDayOf(month);
        while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        return cal.get(Calendar.DAY_OF_MONTH);
    }

    private static boolean hasAnyPlan(SQLiteDatabase db, int userId) {
        String id = String.valueOf(userId);
        try (Cursor c = db.rawQuery("SELECT 1 FROM plan_budgets WHERE user_id = ? "
                + "UNION ALL SELECT 1 FROM plan_expenses WHERE user_id = ? LIMIT 1",
                new String[]{id, id})) {
            return c.moveToFirst();
        }
    }

    public List<PlanExpense> getExpenses(int userId, String month) {
        return queryExpenses("substr(date, 1, 7) = ?", userId, month);
    }

    public List<PlanExpense> getExpensesOfDay(int userId, String date) {
        return queryExpenses("date = ?", userId, date);
    }

    private List<PlanExpense> queryExpenses(String condition, int userId, String value) {
        List<PlanExpense> list = new ArrayList<>();
        SQLiteDatabase db = DatabaseHelper.open(context);
        try (Cursor c = db.rawQuery("SELECT id, user_id, date, name, amount FROM plan_expenses "
                        + "WHERE user_id = ? AND " + condition + " ORDER BY date ASC, id ASC",
                new String[]{String.valueOf(userId), value})) {
            while (c.moveToNext()) {
                PlanExpense e = new PlanExpense();
                e.id = c.getInt(0);
                e.userId = c.getInt(1);
                e.date = c.getString(2);
                e.name = c.getString(3);
                e.amount = c.getLong(4);
                list.add(e);
            }
        }
        return list;
    }

    public void insertExpense(PlanExpense e) {
        DatabaseHelper.open(context).execSQL(
                "INSERT INTO plan_expenses (user_id, date, name, amount) VALUES (?, ?, ?, ?)",
                new Object[]{e.userId, e.date, e.name, e.amount});
    }

    public void updateExpense(PlanExpense e) {
        DatabaseHelper.open(context).execSQL(
                "UPDATE plan_expenses SET date = ?, name = ?, amount = ? WHERE id = ? AND user_id = ?",
                new Object[]{e.date, e.name, e.amount, e.id, e.userId});
    }

    public void deleteExpense(int id, int userId) {
        DatabaseHelper.open(context).execSQL(
                "DELETE FROM plan_expenses WHERE id = ? AND user_id = ?", new Object[]{id, userId});
    }

    public long getLimit(int userId, String month) {
        SQLiteDatabase db = DatabaseHelper.open(context);
        try (Cursor c = db.rawQuery(
                "SELECT limit_amount FROM plan_budgets WHERE user_id = ? AND month = ?",
                new String[]{String.valueOf(userId), month})) {
            return c.moveToFirst() ? c.getLong(0) : DEFAULT_LIMIT;
        }
    }

    public void saveLimit(int userId, String month, long limit) {
        DatabaseHelper.open(context).execSQL(
                "INSERT OR REPLACE INTO plan_budgets (user_id, month, limit_amount) VALUES (?, ?, ?)",
                new Object[]{userId, month, limit});
    }

    public int copyCategoryBudgets(int userId, String fromMonth, String toMonth) {
        BudgetRepository budgets = new BudgetRepository(context);
        int copied = 0;
        for (Budget b : budgets.getByMonth(userId, fromMonth)) {
            if (budgets.exists(userId, b.categoryId, toMonth, -1)) continue;
            budgets.insert(userId, b.categoryId, toMonth, b.limitAmount);
            copied++;
        }
        return copied;
    }
}
