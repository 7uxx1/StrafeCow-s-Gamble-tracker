package com.donuttracker;

public final class Money {
    private Money() {}

    /** Parses things like "250M", "1.5b", "$10,000", "3k". */
    public static double parse(String s) {
        s = s.replace("$", "").replace(",", "").replace(" ", "").trim().toLowerCase();
        while (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        if (s.isEmpty()) throw new NumberFormatException("empty");
        double mult = 1;
        char last = s.charAt(s.length() - 1);
        switch (last) {
            case 'k' -> mult = 1e3;
            case 'm' -> mult = 1e6;
            case 'b' -> mult = 1e9;
            case 't' -> mult = 1e12;
            default -> {}
        }
        if (mult != 1) s = s.substring(0, s.length() - 1);
        return Double.parseDouble(s) * mult;
    }

    public static String compact(double v) {
        boolean neg = v < 0;
        v = Math.abs(v);
        String out;
        if (v >= 1e12) out = trim(v / 1e12) + "T";
        else if (v >= 1e9) out = trim(v / 1e9) + "B";
        else if (v >= 1e6) out = trim(v / 1e6) + "M";
        else if (v >= 1e3) out = trim(v / 1e3) + "K";
        else out = trim(v);
        return (neg ? "-" : "") + out;
    }

    public static String format(double v) {
        String c = compact(v);
        return c.startsWith("-") ? "-$" + c.substring(1) : "$" + c;
    }

    public static String full(double v) {
        return "$" + String.format(java.util.Locale.US, "%,.0f", Math.abs(v));
    }

    private static String trim(double x) {
        String s = String.format(java.util.Locale.US, "%.2f", x);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }
}
