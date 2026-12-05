package com.skinroutine.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import java.time.LocalDate;

/** Builds the alarm-style notifications with Applied / Later / Skip buttons. */
public final class Notifier {
    static final String CH_ALARM = "routine_alarm";
    static final String CH_WASH = "wash_off";
    static final int ID_MORNING = 101;
    static final int ID_NIGHT = 102;
    static final int ID_WASH = 103;

    private Notifier() {}

    public static void createChannels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        AudioAttributes alarmAudio = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();

        NotificationChannel alarm = new NotificationChannel(CH_ALARM, "Routine alarms",
                NotificationManager.IMPORTANCE_HIGH);
        alarm.setDescription("Morning and night skincare reminders");
        alarm.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAudio);
        alarm.enableVibration(true);
        alarm.setVibrationPattern(new long[]{0, 600, 400, 600, 400, 600});
        alarm.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(alarm);

        NotificationChannel wash = new NotificationChannel(CH_WASH, "Wash-off timer",
                NotificationManager.IMPORTANCE_HIGH);
        wash.setDescription("Tells you when to wash off B-Diff A");
        wash.enableVibration(true);
        nm.createNotificationChannel(wash);
    }

    public static void showRoutine(Context c, LocalDate d, String slot) {
        boolean morning = Store.MORNING.equals(slot);
        String title = (morning ? "☀️ Morning routine" : "🌙 Night routine")
                + (Plan.isMaintenance(c, d) ? " · Maintenance" : " · Week " + Plan.week(c, d));
        String task = morning ? Plan.morningTask(c, d) : Plan.nightTask(c, d);
        String tip = morning ? Plan.morningTip(c, d) : Plan.nightTip(c, d);

        Intent open = new Intent(c, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_RINGING, slot);
        PendingIntent openPi = PendingIntent.getActivity(c, morning ? 11 : 12, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(c, CH_ALARM)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(task)
                .setStyle(new Notification.BigTextStyle().bigText(task + "\n\n" + tip))
                .setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(openPi)
                .setFullScreenIntent(openPi, true)
                .setAutoCancel(true)
                .setOngoing(true)
                .addAction(action(c, AlarmReceiver.ACTION_DONE, slot, d, "✓ Applied", morning ? 21 : 22))
                .addAction(action(c, AlarmReceiver.ACTION_LATER, slot, d, "⏰ Later (30 min)", morning ? 31 : 32))
                .addAction(action(c, AlarmReceiver.ACTION_SKIP, slot, d, "✕ Skip today", morning ? 41 : 42));

        Notification n = b.build();
        if (Store.insistent(c)) n.flags |= Notification.FLAG_INSISTENT;
        c.getSystemService(NotificationManager.class).notify(morning ? ID_MORNING : ID_NIGHT, n);
    }

    public static void showWashOff(Context c, LocalDate d) {
        Intent open = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent openPi = PendingIntent.getActivity(c, 13, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, CH_WASH)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("🚿 Wash off B-Diff A now")
                .setContentText("1 hour is up. Wash your face, then apply Moduseb.")
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .addAction(action(c, AlarmReceiver.ACTION_WASHED, Store.NIGHT, d, "✓ Washed off", 51))
                .build();
        c.getSystemService(NotificationManager.class).notify(ID_WASH, n);
    }

    public static void cancel(Context c, String slot) {
        c.getSystemService(NotificationManager.class)
                .cancel(Store.MORNING.equals(slot) ? ID_MORNING : ID_NIGHT);
    }

    public static void cancelWash(Context c) {
        c.getSystemService(NotificationManager.class).cancel(ID_WASH);
    }

    private static Notification.Action action(Context c, String act, String slot, LocalDate d,
                                              String label, int rc) {
        Intent i = new Intent(c, AlarmReceiver.class)
                .setAction(act)
                .putExtra(AlarmReceiver.EXTRA_SLOT, slot)
                .putExtra(AlarmReceiver.EXTRA_DATE, d.toString());
        PendingIntent p = PendingIntent.getBroadcast(c, rc, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(null, label, p).build();
    }
}
