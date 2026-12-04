package sk.donuthelper;

import java.util.regex.*;

public class Money {
    public static double parse(String num, String suffix) {
        double v = Double.parseDouble(num.replace(",", ""));
        switch (suffix == null ? "" : suffix.toLowerCase()) {
            case "k" -> v *= 1e3;
            case "m" -> v *= 1e6;
            case "b" -> v *= 1e9;
            case "t" -> v *= 1e12;
            default -> {}
        }
        return v;
    }

    /** "1m", "500k", "2.5b", "1000000" */
    public static double parseShort(String s) {
        Matcher m = Pattern.compile("(?i)\\$?([0-9][0-9.,]*)\\s*([kmbt]?)").matcher(s.trim());
        if (!m.matches()) throw new NumberFormatException(s);
        return parse(m.group(1), m.group(2));
    }

    public static String fmt(double v) {
        if (v >= 1e12) return String.format("%.2fT", v / 1e12);
        if (v >= 1e9) return String.format("%.2fB", v / 1e9);
        if (v >= 1e6) return String.format("%.2fM", v / 1e6);
        if (v >= 1e3) return String.format("%.2fK", v / 1e3);
        return String.format("%.0f", v);
    }
}
