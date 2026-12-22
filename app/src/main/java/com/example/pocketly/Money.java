package com.example.pocketly;

import java.util.Locale;

public final class Money {
    private Money() {
    }

    public static String format(long amount) {
        String number = String.format(Locale.US, "%,d", Math.abs(amount)).replace(',', '.');
        return (amount < 0 ? "-" : "") + number + " ₫";
    }

    public static String formatSigned(long amount) {
        return (amount >= 0 ? "+" : "") + format(amount);
    }
}
