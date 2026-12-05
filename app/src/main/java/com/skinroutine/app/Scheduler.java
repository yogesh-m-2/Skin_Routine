package com.skinroutine.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Sets the daily alarms, snoozes and the wash-off timer. */
public final class Scheduler {
    static final int RC_MORNING = 1;
    static final int RC_NIGHT = 2;
    static final int RC_SNOOZE_MORNING = 3;
    static final int RC_SNOOZE_NIGHT = 4;
    static final int RC_WASH = 5;

    private Scheduler() {}

    /** (Re)schedules the next morning and night alarms. Safe to call any time. */
    public static void scheduleDaily(Context c) {
        scheduleNextFor(c, Store.MORNING);
        scheduleNextFor(c, Store.NIGHT);
    }

    private static void scheduleNextFor(Context c, String slot) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime t = LocalDate.now().atTime(Store.hour(c, slot), Store.minute(c, slot));
        if (!t.isAfter(now)) t = t.plusDays(1);
        Intent i = new Intent(c, AlarmReceiver.class)
                .setAction(AlarmReceiver.ACTION_ALARM)
                .putExtra(AlarmReceiver.EXTRA_SLOT, slot);
        int rc = Store.MORNING.equals(slot) ? RC_MORNING : RC_NIGHT;
        setExact(c, millis(t), rc, i);
    }

    public static void snooze(Context c, LocalDate d, String slot, int minutes) {
        long at = System.currentTimeMillis() + minutes * 60_000L;
        Store.setStatus(c, d, slot, Store.LATER);
        Store.setSnoozeAt(c, d, slot, at);
        Intent i = new Intent(c, AlarmReceiver.class)
                .setAction(AlarmReceiver.ACTION_SNOOZE_FIRE)
                .putExtra(AlarmReceiver.EXTRA_SLOT, slot)
                .putExtra(AlarmReceiver.EXTRA_DATE, d.toString());
        int rc = Store.MORNING.equals(slot) ? RC_SNOOZE_MORNING : RC_SNOOZE_NIGHT;
        setExact(c, at, rc, i);
    }

    public static void cancelSnooze(Context c, String slot) {
        int rc = Store.MORNING.equals(slot) ? RC_SNOOZE_MORNING : RC_SNOOZE_NIGHT;
        cancel(c, rc, new Intent(c, AlarmReceiver.class).setAction(AlarmReceiver.ACTION_SNOOZE_FIRE));
    }

    public static void scheduleWashOff(Context c, LocalDate d, int minutes) {
        long at = System.currentTimeMillis() + minutes * 60_000L;
        Store.setWashOffAt(c, d, at);
        Intent i = new Intent(c, AlarmReceiver.class)
                .setAction(AlarmReceiver.ACTION_WASH)
                .putExtra(AlarmReceiver.EXTRA_DATE, d.toString());
        setExact(c, at, RC_WASH, i);
    }

    public static void cancelWashOff(Context c, LocalDate d) {
        Store.setWashOffAt(c, d, 0);
        cancel(c, RC_WASH, new Intent(c, AlarmReceiver.class).setAction(AlarmReceiver.ACTION_WASH));
    }

    private static long millis(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static PendingIntent pi(Context c, int rc, Intent i) {
        return PendingIntent.getBroadcast(c, rc, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void setExact(Context c, long at, int rc, Intent i) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent p = pi(c, rc, i);
        boolean exactAllowed = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        if (exactAllowed) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        } else {
            // Falls back to an inexact alarm (may be a few minutes late).
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        }
    }

    private static void cancel(Context c, int rc, Intent i) {
        c.getSystemService(AlarmManager.class).cancel(pi(c, rc, i));
    }
}
