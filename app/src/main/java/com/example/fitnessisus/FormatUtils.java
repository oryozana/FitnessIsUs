package com.example.fitnessisus;

import java.util.Locale;

public final class FormatUtils {

    private FormatUtils() {
    }

    public static String capitalize(String raw) {
        if (raw == null || raw.isEmpty())
            return "";
        return raw.substring(0, 1).toUpperCase(Locale.getDefault()) + raw.substring(1);
    }

    public static String formatDecimal(double value) {
        double rounded = Math.round(value * 10.0) / 10.0;
        if (rounded == (long) rounded)
            return String.valueOf((long) rounded);
        return String.valueOf(rounded);
    }

    public static String formatFoodSummary(double grams, double calories, double proteins, double fats) {
        return Math.round(grams) + "g • "
                + Math.round(calories) + " kcal • P: "
                + formatDecimal(proteins) + "g • F: "
                + formatDecimal(fats) + "g";
    }

    public static int parseInt(String text, int fallback) {
        if (text == null)
            return fallback;
        String trimmed = text.trim();
        if (trimmed.isEmpty())
            return fallback;
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static double parseDouble(String text, double fallback) {
        if (text == null)
            return fallback;
        String trimmed = text.trim();
        if (trimmed.isEmpty() || trimmed.equals("."))
            return fallback;
        try {
            return Double.parseDouble(trimmed);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static int safePercentage(double ate, double target) {
        if (target <= 0 || ate <= 0)
            return 0;
        long pct = Math.round((ate / target) * 100.0);
        if (pct > 9999)
            return 9999;
        return (int) pct;
    }
}
