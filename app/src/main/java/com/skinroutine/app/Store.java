package com.skinroutine.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;

/** Everything the app remembers, kept in SharedPreferences on the phone. */
public final class Store {
    public static final String MORNING = "m";
    public static final String NIGHT = "n";

    public static final String DONE = "done";
    public static final String SKIP = "skip";
    public static final String LATER = "later";

    private Store() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("skin_routine", Context.MODE_PRIVATE);
    }

    // ---- statuses ----
    public static String status(Context c, LocalDate d, String slot) {
        return p(c).getString("s_" + d + "_" + slot, null);
    }

    public static void setStatus(Context c, LocalDate d, String slot, String value) {
        p(c).edit().putString("s_" + d + "_" + slot, value).apply();
    }

    public static boolean isClosed(Context c, LocalDate d, String slot) {
        String s = status(c, d, slot);
        return DONE.equals(s) || SKIP.equals(s);
    }

    // ---- notes ----
    public static String note(Context c, LocalDate d) {
        return p(c).getString("note_" + d, "");
    }

    public static void setNote(Context c, LocalDate d, String text) {
        p(c).edit().putString("note_" + d, text).apply();
    }

    // ---- wash-off time (epoch millis) ----
    public static long washOffAt(Context c, LocalDate d) {
        return p(c).getLong("wash_" + d, 0);
    }

    public static void setWashOffAt(Context c, LocalDate d, long millis) {
        p(c).edit().putLong("wash_" + d, millis).apply();
    }

    // ---- snooze time (epoch millis) ----
    public static long snoozeAt(Context c, LocalDate d, String slot) {
        return p(c).getLong("snz_" + d + "_" + slot, 0);
    }

    public static void setSnoozeAt(Context c, LocalDate d, String slot, long millis) {
        p(c).edit().putLong("snz_" + d + "_" + slot, millis).apply();
    }

    // ---- settings ----
    public static LocalDate startDate(Context c) {
        return LocalDate.parse(p(c).getString("start", "2026-11-30"));
    }

    public static void setStartDate(Context c, LocalDate d) {
        p(c).edit().putString("start", d.toString()).apply();
    }

    public static int hour(Context c, String slot) {
        return p(c).getInt("h_" + slot, MORNING.equals(slot) ? 8 : 21);
    }

    public static int minute(Context c, String slot) {
        return p(c).getInt("min_" + slot, MORNING.equals(slot) ? 0 : 30);
    }

    public static void setTime(Context c, String slot, int h, int m) {
        p(c).edit().putInt("h_" + slot, h).putInt("min_" + slot, m).apply();
    }

    /** When true, the alarm sound repeats until the user answers. */
    public static boolean insistent(Context c) {
        return p(c).getBoolean("insistent", true);
    }

    public static void setInsistent(Context c, boolean v) {
        p(c).edit().putBoolean("insistent", v).apply();
    }
}
