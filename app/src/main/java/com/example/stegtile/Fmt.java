package com.example.stegtile;

/** Formatting helpers for the tile. */
final class Fmt {
    static final String MISSING = "–"; // en dash, shown when a value is not available

    private Fmt() {}

    /** 7842 -> "7 842" (plain space as thousands separator). */
    static String grouped(long n) {
        String s = Long.toString(n);
        StringBuilder b = new StringBuilder();
        int count = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            b.append(s.charAt(i));
            if (++count % 3 == 0 && i > 0) {
                b.append(' ');
            }
        }
        return b.reverse().toString();
    }
}
