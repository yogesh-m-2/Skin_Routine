package com.skinroutine.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.time.LocalDate;

/** Handles the alarms firing and the buttons pressed on notifications. */
public class AlarmReceiver extends BroadcastReceiver {
    static final String ACTION_ALARM = "com.skinroutine.app.ALARM";
    static final String ACTION_SNOOZE_FIRE = "com.skinroutine.app.SNOOZE_FIRE";
    static final String ACTION_DONE = "com.skinroutine.app.DONE";
    static final String ACTION_LATER = "com.skinroutine.app.LATER";
    static final String ACTION_SKIP = "com.skinroutine.app.SKIP";
    static final String ACTION_WASH = "com.skinroutine.app.WASH";
    static final String ACTION_WASHED = "com.skinroutine.app.WASHED";
    static final String EXTRA_SLOT = "slot";
    static final String EXTRA_DATE = "date";

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();
        if (action == null) return;
        Notifier.createChannels(c);

        String slot = intent.getStringExtra(EXTRA_SLOT);
        String ds = intent.getStringExtra(EXTRA_DATE);
        LocalDate d = ds != null ? LocalDate.parse(ds) : LocalDate.now();

        switch (action) {
            case Intent.ACTION_BOOT_COMPLETED:
            case Intent.ACTION_MY_PACKAGE_REPLACED:
            case Intent.ACTION_TIME_CHANGED:
            case Intent.ACTION_TIMEZONE_CHANGED:
                Scheduler.scheduleDaily(c);
                break;

            case ACTION_ALARM:
                if (!Store.isClosed(c, d, slot)) Notifier.showRoutine(c, d, slot);
                Scheduler.scheduleDaily(c); // set up tomorrow's alarm
                break;

            case ACTION_SNOOZE_FIRE:
                if (!Store.isClosed(c, d, slot)) Notifier.showRoutine(c, d, slot);
                break;

            case ACTION_DONE:
                markDone(c, d, slot);
                break;

            case ACTION_LATER:
                Notifier.cancel(c, slot);
                Scheduler.snooze(c, d, slot, 30);
                break;

            case ACTION_SKIP:
                Notifier.cancel(c, slot);
                Scheduler.cancelSnooze(c, slot);
                Store.setStatus(c, d, slot, Store.SKIP);
                break;

            case ACTION_WASH:
                if (Store.washOffAt(c, d) > 0) Notifier.showWashOff(c, d);
                break;

            case ACTION_WASHED:
                Notifier.cancelWash(c);
                Scheduler.cancelWashOff(c, d);
                break;
        }
    }

    /** Shared by the notification button and the in-app button. */
    static void markDone(Context c, LocalDate d, String slot) {
        Notifier.cancel(c, slot);
        Scheduler.cancelSnooze(c, slot);
        Store.setStatus(c, d, slot, Store.DONE);
        if (Store.NIGHT.equals(slot)) {
            int mins = Plan.washOffMinutes(c, d);
            if (mins > 0) Scheduler.scheduleWashOff(c, d, mins);
        }
    }
}
