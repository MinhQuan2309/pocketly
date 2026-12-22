package com.example.pocketly;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class PinActivity extends AppCompatActivity {
    public static final String EXTRA_MODE = "mode";
    public static final String MODE_UNLOCK = "unlock";
    public static final String MODE_SETUP = "setup";
    public static final String MODE_CHANGE = "change";
    public static final String MODE_DISABLE = "disable";

    private static final int PIN_LENGTH = 4;

    private static boolean unlocked = false;

    public static boolean needsUnlock(Context context) {
        return Session.isPinEnabled(context) && !unlocked;
    }

    public static void markUnlocked() {
        unlocked = true;
    }

    private String mode;
    private final StringBuilder input = new StringBuilder();
    private String firstPin = null;
    private boolean oldPinVerified = false;

    private TextView tvTitle, tvMessage;
    private LinearLayout layoutDots;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin);

        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) mode = MODE_UNLOCK;

        tvTitle = findViewById(R.id.tvPinTitle);
        tvMessage = findViewById(R.id.tvPinMessage);
        layoutDots = findViewById(R.id.layoutDots);

        GridLayout grid = findViewById(R.id.gridKeypad);
        for (int i = 0; i < grid.getChildCount(); i++) {
            View key = grid.getChildAt(i);
            if (key.getTag() != null) {
                String digit = key.getTag().toString();
                key.setOnClickListener(v -> onDigit(digit));
            }
        }

        ImageButton btnDelete = findViewById(R.id.btnDelete);
        btnDelete.setOnClickListener(v -> onDelete());

        showStart();
    }

    private void showStart() {
        if (MODE_SETUP.equals(mode)) {
            showStep(R.string.pin_title_setup, R.string.pin_hint);
        } else if (MODE_CHANGE.equals(mode)) {
            showStep(R.string.pin_title_current, R.string.pin_hint);
        } else {
            showStep(R.string.pin_title_unlock, R.string.pin_hint);
        }
    }

    private void showStep(int titleRes, int messageRes) {
        tvTitle.setText(titleRes);
        tvMessage.setText(messageRes);
        tvMessage.setTextColor(ContextCompat.getColor(this, R.color.grey_500));
        input.setLength(0);
        updateDots(false);
    }

    private void showError(int messageRes) {
        tvMessage.setText(messageRes);
        tvMessage.setTextColor(ContextCompat.getColor(this, R.color.error_300));
        updateDots(true);
        input.setLength(0);
        layoutDots.postDelayed(() -> updateDots(false), 600);
    }

    private void onDigit(String digit) {
        if (input.length() >= PIN_LENGTH) return;
        input.append(digit);
        updateDots(false);

        if (input.length() == PIN_LENGTH) {
            layoutDots.postDelayed(this::checkPin, 150);
        }
    }

    private void onDelete() {
        if (input.length() > 0) {
            input.deleteCharAt(input.length() - 1);
            updateDots(false);
        }
    }

    private void updateDots(boolean error) {
        for (int i = 0; i < layoutDots.getChildCount(); i++) {
            View dot = layoutDots.getChildAt(i);
            if (error) {
                dot.setBackgroundResource(R.drawable.bg_pin_dot_error);
            } else if (i < input.length()) {
                dot.setBackgroundResource(R.drawable.bg_pin_dot_filled);
            } else {
                dot.setBackgroundResource(R.drawable.bg_pin_dot);
            }
        }
    }

    private void checkPin() {
        String pin = input.toString();
        String savedPin = Session.getPinCode(this);

        if (MODE_UNLOCK.equals(mode)) {
            if (pin.equals(savedPin)) {
                unlocked = true;
                Intent home = new Intent(this, MainActivity.class);
                home.putExtra(MainActivity.EXTRA_OPEN_ADD_TRANSACTION, getIntent()
                        .getBooleanExtra(MainActivity.EXTRA_OPEN_ADD_TRANSACTION, false));
                startActivity(home);
                finish();
            } else {
                showError(R.string.pin_wrong);
            }

        } else if (MODE_DISABLE.equals(mode)) {
            if (pin.equals(savedPin)) {
                Session.savePin(this, false, "");
                Toast.makeText(this, R.string.pin_disabled, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                showError(R.string.pin_wrong);
            }

        } else if (MODE_CHANGE.equals(mode) && !oldPinVerified) {
            if (pin.equals(savedPin)) {
                oldPinVerified = true;
                showStep(R.string.pin_title_setup, R.string.pin_hint);
            } else {
                showError(R.string.pin_wrong);
            }

        } else {
            if (firstPin == null) {
                firstPin = pin;
                showStep(R.string.pin_title_confirm, R.string.pin_hint_confirm);
            } else if (pin.equals(firstPin)) {
                Session.savePin(this, true, pin);
                unlocked = true;
                int message = MODE_CHANGE.equals(mode) ? R.string.pin_changed : R.string.pin_enabled;
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                firstPin = null;
                tvTitle.setText(R.string.pin_title_setup);
                showError(R.string.pin_not_match);
            }
        }
    }
}
