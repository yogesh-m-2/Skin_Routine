package com.skinroutine.app;

import android.content.Context;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** The 8-week plan: which routine belongs to which day. */
public final class Plan {
    public static final int TOTAL_DAYS = 56;

    private Plan() {}

    /** Day index from the start date (0 = first day). Negative before the start. */
    public static long dayIndex(Context c, LocalDate d) {
        return ChronoUnit.DAYS.between(Store.startDate(c), d);
    }

    /** Week number 1..8, or 9+ once the 8 weeks are over (maintenance). */
    public static int week(Context c, LocalDate d) {
        long i = dayIndex(c, d);
        if (i < 0) return 0;
        return (int) (i / 7) + 1;
    }

    public static boolean isMaintenance(Context c, LocalDate d) {
        return dayIndex(c, d) >= TOTAL_DAYS;
    }

    private static boolean isGelNight(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        return w == DayOfWeek.MONDAY || w == DayOfWeek.WEDNESDAY || w == DayOfWeek.FRIDAY;
    }

    private static boolean isDemelanNight(LocalDate d) {
        DayOfWeek w = d.getDayOfWeek();
        return w == DayOfWeek.TUESDAY || w == DayOfWeek.THURSDAY || w == DayOfWeek.SATURDAY;
    }

    public static String morningTask(Context c, LocalDate d) {
        int wk = week(c, d);
        if (wk <= 1) return "Wash → Moduseb → sunscreen";
        return "Wash → niacinamide → Moduseb → sunscreen";
    }

    public static String morningTip(Context c, LocalDate d) {
        String tip = "Sunscreen every day: retinoids make skin sun-sensitive. Shave now, not before the gel tonight.";
        if (d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            tip += "\nSunday: take a progress photo (same light, same angle).";
        }
        return tip;
    }

    public static String nightTask(Context c, LocalDate d) {
        if (isGelNight(d)) return "B-Diff A (1 hr) → wash off → Moduseb";
        if (isDemelanNight(d) && week(c, d) >= 3) return "Demelan → Moduseb";
        return "Moduseb only";
    }

    public static String nightTip(Context c, LocalDate d) {
        if (isGelNight(d)) {
            return "Thin layer on dry skin. Keep a finger's width from beard, eyebrows and hairline. Use a white towel and pillowcase.";
        }
        if (isDemelanNight(d) && week(c, d) >= 3) {
            return "Night only. Thin layer on dark marks. No scrubs or peels.";
        }
        return "Rest night: just moisturise.";
    }

    /** Minutes until the gel must be washed off, or 0 if no wash-off is needed. */
    public static int washOffMinutes(Context c, LocalDate d) {
        return isGelNight(d) ? 60 : 0;
    }

    /** A one-line message for special days, or null. */
    public static String banner(Context c, LocalDate d) {
        long i = dayIndex(c, d);
        if (i < 0) return "Plan starts on " + Store.startDate(c) + ".";
        if (i == 7) return "Week 2 starts today: add niacinamide to your morning.";
        if (i == 14) return "Week 3 starts today: add Demelan on Tue / Thu / Sat nights.";
        if (i == 55) return "Week 8 review today. Compare with your first photo. Clearly better → maintenance. Not better → adjust the plan.";
        if (i >= TOTAL_DAYS) return "Maintenance mode: keep one retinoid (B-Diff A or Revize Micro) 2–3 nights a week. Don't stop everything.";
        if (i < 28) return "Weeks 1–4: some dryness and a few new pimples are normal. Keep going.";
        return null;
    }
}
