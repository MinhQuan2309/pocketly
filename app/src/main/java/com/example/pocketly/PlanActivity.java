package com.example.pocketly;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PlanActivity extends AppCompatActivity {
    private static final String STATE_MONTH = "month";

    private PlanRepository repository;
    private RecurringRepository recurringRepository;
    private BudgetRepository budgetRepository;
    private int userId;
    private String month;

    private TextView tvMonth;
    private ImageButton btnPrevMonth;
    private LinearLayout layoutCalendar;
    private MaterialCardView cardLimit;
    private TextView tvLimitAmount;
    private TextView tvLimitOver;
    private LinearProgressIndicator progressLimit;
    private TextView tvLimitStatus;
    private TextView tvRecurringTotal;
    private TextView tvBudgetTotal;
    private TextView tvExtraTotal;
    private LinearLayout listRecurring;
    private LinearLayout listBudget;
    private LinearLayout listExtra;
    private Button btnCopyBudget;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_plan);

        repository = new PlanRepository(this);
        recurringRepository = new RecurringRepository(this);
        budgetRepository = new BudgetRepository(this);
        userId = CategoryRepository.resolveUserId(this);
        month = savedInstanceState != null
                ? savedInstanceState.getString(STATE_MONTH) : PlanRepository.nextMonth();
        repository.seedSampleIfFirstTime(userId, PlanRepository.nextMonth());

        tvMonth = findViewById(R.id.tvMonth);
        btnPrevMonth = findViewById(R.id.btnPrevMonth);
        layoutCalendar = findViewById(R.id.layoutCalendar);
        cardLimit = findViewById(R.id.cardLimit);
        tvLimitAmount = findViewById(R.id.tvLimitAmount);
        tvLimitOver = findViewById(R.id.tvLimitOver);
        progressLimit = findViewById(R.id.progressLimit);
        tvLimitStatus = findViewById(R.id.tvLimitStatus);
        tvRecurringTotal = findViewById(R.id.tvRecurringTotal);
        tvBudgetTotal = findViewById(R.id.tvBudgetTotal);
        tvExtraTotal = findViewById(R.id.tvExtraTotal);
        listRecurring = findViewById(R.id.listRecurring);
        listBudget = findViewById(R.id.listBudget);
        listExtra = findViewById(R.id.listExtra);
        btnCopyBudget = findViewById(R.id.btnCopyBudget);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnPrevMonth.setOnClickListener(v -> changeMonth(-1));
        findViewById(R.id.btnNextMonth).setOnClickListener(v -> changeMonth(1));
        cardLimit.setOnClickListener(v -> showLimitDialog());
        findViewById(R.id.btnManageRecurring).setOnClickListener(v -> openRecurring());
        findViewById(R.id.btnAddBudget).setOnClickListener(v -> openBudget(-1));
        btnCopyBudget.setOnClickListener(v -> copyBudgets());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_MONTH, month);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPlan();
    }

    private void changeMonth(int delta) {
        month = BudgetRepository.shiftMonth(month, delta);
        loadPlan();
    }

    private void loadPlan() {
        tvMonth.setText(BudgetRepository.formatMonthLabel(month));
        boolean canGoBack = month.compareTo(BudgetRepository.currentMonth()) > 0;
        btnPrevMonth.setEnabled(canGoBack);
        btnPrevMonth.setAlpha(canGoBack ? 1f : 0.3f);

        List<PlanExpense> extras = repository.getExpenses(userId, month);
        long recurringTotal = showRecurring(recurringRepository.getAll(userId));
        long budgetTotal = showBudgets(budgetRepository.getByMonth(userId, month));
        long extraTotal = showExtras(extras);
        showCalendar(extras);
        showLimit(recurringTotal, budgetTotal, extraTotal);
    }

    private void showLimit(long recurringTotal, long budgetTotal, long extraTotal) {
        long limit = repository.getLimit(userId, month);
        long total = recurringTotal + budgetTotal + extraTotal;
        boolean over = total > limit;
        int percent = (int) Math.min(999, Math.round(total * 100.0 / limit));

        int barColor = R.color.primary_300;
        if (over) {
            barColor = R.color.error_300;
        } else if (percent >= 80) {
            barColor = R.color.warning_300;
        }

        tvLimitAmount.setText(Money.format(limit));
        progressLimit.setProgress(Math.min(100, percent));
        progressLimit.setIndicatorColor(getColor(barColor));
        cardLimit.setCardBackgroundColor(getColor(over ? R.color.error_25 : R.color.grey_0));
        cardLimit.setStrokeColor(getColor(over ? R.color.error_300 : R.color.grey_100));

        tvLimitOver.setVisibility(over ? View.VISIBLE : View.GONE);
        tvLimitOver.setText(getString(R.string.plan_over_format, Money.format(total - limit)));

        String planned = getString(R.string.plan_total_format, Money.format(total), percent);
        tvLimitStatus.setText(over ? planned : planned + "\n"
                + getString(R.string.budget_remaining_format, Money.format(limit - total)));
    }

    private long showRecurring(List<RecurringRepository.Recurring> items) {
        listRecurring.removeAllViews();
        long total = 0;
        for (RecurringRepository.Recurring r : items) {
            if (r.isIncome()) continue;
            total += r.amount;
            boolean hasNote = r.note != null && !r.note.trim().isEmpty();
            View row = createRow(listRecurring, r.categoryIcon,
                    CategoryRepository.parseColor(r.categoryColor),
                    hasNote ? r.note : r.categoryName,
                    getString(R.string.recurring_schedule_format, r.dayOfMonth, r.walletName),
                    r.amount, null);
            row.setOnClickListener(v -> openRecurring());
        }
        if (total == 0) addEmptyText(listRecurring, R.string.plan_recurring_empty);
        tvRecurringTotal.setText(Money.format(total));
        return total;
    }

    private long showBudgets(List<Budget> items) {
        listBudget.removeAllViews();
        long total = 0;
        for (Budget b : items) {
            total += b.limitAmount;
            View row = createRow(listBudget, b.categoryIcon,
                    CategoryRepository.parseColor(b.categoryColor), b.categoryName,
                    getString(R.string.plan_tap_to_edit), b.limitAmount,
                    v -> confirmDeleteBudget(b));
            row.setOnClickListener(v -> openBudget(b.id));
        }
        if (items.isEmpty()) addEmptyText(listBudget, R.string.plan_budget_empty);
        tvBudgetTotal.setText(Money.format(total));

        String previous = BudgetRepository.shiftMonth(month, -1);
        boolean canCopy = items.isEmpty() && !budgetRepository.getByMonth(userId, previous).isEmpty();
        btnCopyBudget.setVisibility(canCopy ? View.VISIBLE : View.GONE);
        btnCopyBudget.setText(getString(R.string.plan_copy_budget_format,
                BudgetRepository.formatMonthLabel(previous)));
        return total;
    }

    private long showExtras(List<PlanExpense> items) {
        listExtra.removeAllViews();
        long total = 0;
        for (PlanExpense e : items) {
            total += e.amount;
            View row = createRow(listExtra, null, getColor(R.color.primary_300), e.name,
                    formatDay(e.getDay()), e.amount, v -> confirmDeleteExtra(e, this::loadPlan));
            row.setOnClickListener(v -> showDayDialog(e.getDay()));
        }
        if (items.isEmpty()) addEmptyText(listExtra, R.string.plan_extra_empty);
        tvExtraTotal.setText(Money.format(total));
        return total;
    }

    private View createRow(LinearLayout parent, String icon, int color, String name,
                           String detail, long amount, View.OnClickListener onDelete) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_plan_row, parent, false);
        ImageView ivIcon = row.findViewById(R.id.ivIcon);
        ivIcon.setImageResource(icon == null
                ? R.drawable.ic_calendar : CategoryRepository.getIconResId(icon));
        ivIcon.setImageTintList(ColorStateList.valueOf(color));
        ivIcon.setBackgroundTintList(ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 38)));

        ((TextView) row.findViewById(R.id.tvName)).setText(name);
        ((TextView) row.findViewById(R.id.tvDetail)).setText(detail);
        ((TextView) row.findViewById(R.id.tvAmount)).setText(Money.format(amount));

        View btnDelete = row.findViewById(R.id.btnDelete);
        btnDelete.setVisibility(onDelete == null ? View.GONE : View.VISIBLE);
        btnDelete.setOnClickListener(onDelete);
        parent.addView(row);
        return row;
    }

    private void addEmptyText(LinearLayout parent, int textRes) {
        TextView tv = new TextView(this, null, 0, R.style.Text_XSmall);
        tv.setText(textRes);
        tv.setPadding(0, dp(12), 0, dp(12));
        parent.addView(tv);
    }

    private void showCalendar(List<PlanExpense> extras) {
        Map<Integer, Long> totals = new HashMap<>();
        for (PlanExpense e : extras) {
            Long old = totals.get(e.getDay());
            totals.put(e.getDay(), (old == null ? 0L : old) + e.amount);
        }

        layoutCalendar.removeAllViews();
        Calendar first = PlanRepository.firstDayOf(month);
        int daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        int offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int weeks = (offset + daysInMonth + 6) / 7;

        for (int week = 0; week < weeks; week++) {
            LinearLayout row = new LinearLayout(this);
            for (int col = 0; col < 7; col++) {
                int day = week * 7 + col - offset + 1;
                boolean inMonth = day >= 1 && day <= daysInMonth;
                View cell = inMonth ? createDayCell(day, totals.get(day)) : new View(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), 1f);
                lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                row.addView(cell, lp);
            }
            layoutCalendar.addView(row);
        }
    }

    private View createDayCell(int day, Long total) {
        boolean isToday = PlanRepository.dateOf(month, day).equals(BudgetRepository.currentDay());
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(dp(12));
        background.setColor(total != null ? getColor(R.color.error_25) : Color.TRANSPARENT);
        background.setStroke(dp(1), getColor(isToday ? R.color.primary_300
                : (total != null ? R.color.error_300 : R.color.grey_100)));
        cell.setBackground(background);

        TextView tvDay = new TextView(this);
        tvDay.setText(String.valueOf(day));
        tvDay.setGravity(Gravity.CENTER);
        tvDay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvDay.setTextColor(getColor(isToday ? R.color.primary_300 : R.color.grey_900));
        if (isToday || total != null) tvDay.setTypeface(null, Typeface.BOLD);
        cell.addView(tvDay);

        if (total != null) {
            TextView tvTotal = new TextView(this);
            tvTotal.setText(shortAmount(total));
            tvTotal.setGravity(Gravity.CENTER);
            tvTotal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            tvTotal.setTextColor(getColor(R.color.error_300));
            tvTotal.setMaxLines(1);
            cell.addView(tvTotal);
        }
        cell.setContentDescription(formatDay(day)
                + (total == null ? "" : ", " + Money.format(total)));
        cell.setOnClickListener(v -> showDayDialog(day));
        return cell;
    }

    private static String shortAmount(long amount) {
        if (amount >= 1_000_000_000L) return trimNumber(amount / 1e9) + "tỷ";
        if (amount >= 1_000_000L) return trimNumber(amount / 1e6) + "tr";
        if (amount >= 1_000L) return amount / 1_000L + "k";
        return String.valueOf(amount);
    }

    private static String trimNumber(double value) {
        double floored = Math.floor(value * 10) / 10;
        return String.format(Locale.US, "%.1f", floored).replace(".0", "").replace('.', ',');
    }

    private String formatDay(int day) {
        Calendar cal = PlanRepository.firstDayOf(month);
        cal.set(Calendar.DAY_OF_MONTH, day);
        String[] names = getResources().getStringArray(R.array.plan_weekdays);
        return String.format(Locale.US, "%s, %02d/%02d/%d", names[cal.get(Calendar.DAY_OF_WEEK) - 1],
                day, cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR));
    }

    private void showDayDialog(int day) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_plan_day, null);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(formatDay(day))
                .setView(view)
                .setPositiveButton(R.string.plan_close, null)
                .create();
        new DayEditor(view, PlanRepository.dateOf(month, day)).render();
        dialog.show();
    }

    private class DayEditor {
        private final String date;
        private final LinearLayout list;
        private final TextView tvTotal;
        private final TextView tvFormTitle;
        private final TextInputLayout tilName;
        private final TextInputLayout tilAmount;
        private final TextInputEditText edtName;
        private final TextInputEditText edtAmount;
        private final Button btnSave;
        private int editingId = -1;

        DayEditor(View view, String date) {
            this.date = date;
            list = view.findViewById(R.id.listDayExpenses);
            tvTotal = view.findViewById(R.id.tvDayTotal);
            tvFormTitle = view.findViewById(R.id.tvFormTitle);
            tilName = view.findViewById(R.id.tilName);
            tilAmount = view.findViewById(R.id.tilAmount);
            edtName = view.findViewById(R.id.edtName);
            edtAmount = view.findViewById(R.id.edtAmount);
            btnSave = view.findViewById(R.id.btnSaveExpense);
            btnSave.setOnClickListener(v -> save());
            startEdit(null);
        }

        void render() {
            list.removeAllViews();
            long total = 0;
            List<PlanExpense> items = repository.getExpensesOfDay(userId, date);
            for (PlanExpense e : items) {
                total += e.amount;
                View row = createRow(list, null, getColor(R.color.primary_300), e.name,
                        getString(R.string.plan_tap_to_edit), e.amount,
                        v -> confirmDeleteExtra(e, () -> {
                            if (editingId == e.id) startEdit(null);
                            render();
                            loadPlan();
                        }));
                row.setOnClickListener(v -> startEdit(e));
            }
            if (items.isEmpty()) addEmptyText(list, R.string.plan_day_empty);
            tvTotal.setText(getString(R.string.plan_day_total_format, Money.format(total)));
        }

        private void startEdit(PlanExpense e) {
            editingId = e == null ? -1 : e.id;
            edtName.setText(e == null ? "" : e.name);
            edtAmount.setText(e == null ? "" : String.valueOf(e.amount));
            tilName.setErrorEnabled(false);
            tilAmount.setErrorEnabled(false);
            tvFormTitle.setText(e == null ? R.string.plan_form_add : R.string.plan_form_edit);
            btnSave.setText(e == null ? R.string.plan_add : R.string.plan_update);
        }

        private void save() {
            String name = textOf(edtName);
            long amount = TransactionRepository.parseAmount(textOf(edtAmount));
            tilName.setError(name.isEmpty() ? getString(R.string.plan_error_name) : null);
            tilAmount.setError(amount <= 0 ? getString(R.string.plan_error_amount) : null);
            if (name.isEmpty() || amount <= 0) return;

            PlanExpense e = new PlanExpense();
            e.id = editingId;
            e.userId = userId;
            e.date = date;
            e.name = name;
            e.amount = amount;
            if (editingId == -1) {
                repository.insertExpense(e);
            } else {
                repository.updateExpense(e);
            }
            startEdit(null);
            hideKeyboard(edtAmount);
            render();
            loadPlan();
        }
    }

    private void showLimitDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_plan_limit, null);
        TextInputLayout tilLimit = view.findViewById(R.id.tilLimit);
        TextInputEditText edtLimit = view.findViewById(R.id.edtLimit);
        edtLimit.setText(String.valueOf(repository.getLimit(userId, month)));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.plan_limit_title_format,
                        BudgetRepository.formatMonthLabel(month).toLowerCase(Locale.ROOT)))
                .setView(view)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.tx_save, null)
                .create();
        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    long limit = TransactionRepository.parseAmount(textOf(edtLimit));
                    if (limit <= 0) {
                        tilLimit.setError(getString(R.string.plan_error_amount));
                        return;
                    }
                    repository.saveLimit(userId, month, limit);
                    dialog.dismiss();
                    loadPlan();
                }));
        dialog.show();
    }

    private void confirmDeleteExtra(PlanExpense e, Runnable afterDelete) {
        confirmDelete(getString(R.string.plan_delete_confirm, e.name), () -> {
            repository.deleteExpense(e.id, userId);
            afterDelete.run();
        });
    }

    private void confirmDeleteBudget(Budget budget) {
        confirmDelete(getString(R.string.budget_delete_confirm, budget.categoryName), () -> {
            budgetRepository.delete(budget.id, userId);
            loadPlan();
        });
    }

    private void confirmDelete(String message, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(this)
                .setMessage(message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.pin_delete, (dialog, which) -> onConfirm.run())
                .show();
    }

    private void copyBudgets() {
        int copied = repository.copyCategoryBudgets(
                userId, BudgetRepository.shiftMonth(month, -1), month);
        Toast.makeText(this, getString(R.string.plan_copied_format, copied), Toast.LENGTH_SHORT).show();
        loadPlan();
    }

    private void openRecurring() {
        startActivity(new Intent(this, RecurringActivity.class));
    }

    private void openBudget(int budgetId) {
        Intent intent = new Intent(this, BudgetEditActivity.class);
        intent.putExtra(BudgetActivity.EXTRA_BUDGET_ID, budgetId);
        intent.putExtra(BudgetActivity.EXTRA_MONTH, month);
        startActivity(intent);
    }

    private static String textOf(TextInputEditText edt) {
        return edt.getText() == null ? "" : edt.getText().toString().trim();
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
