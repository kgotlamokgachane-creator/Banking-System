package bank.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** All money maths goes through here so every value is accurate to 2 decimal places. */
public final class Money {
    private Money() {
    }

    public static double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static BigDecimal toDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    public static String format(double value) {
        return String.format(Locale.US, "BWP %,.2f", value);
    }

    /** Turns text typed by the user ("1,500.50" or "BWP 500") into a rounded amount. */
    public static double parse(String text) {
        if (text == null || text.isBlank()) {
            throw new BankException("Please enter an amount.");
        }
        String cleaned = text.trim().toUpperCase(Locale.ROOT).replace("BWP", "").replace(",", "").replace(" ", "");
        try {
            double value = Double.parseDouble(cleaned);
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new NumberFormatException();
            }
            return round2(value);
        } catch (NumberFormatException e) {
            throw new BankException("'" + text.trim() + "' is not a valid amount.");
        }
    }
}
