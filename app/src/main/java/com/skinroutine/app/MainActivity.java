package com.skinroutine.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/** The single screen: today's routine, notes, progress, history and settings. */
public class MainActivity extends Activity {
    static final String EXTRA_RINGING = "ringing";

    private static final int GREEN = Color.parseColor("#2E7D6B");
    private static final int GREEN_BG = Color.parseColor("#E6F2EE");
    private static final int GREY_BG = Color.parseColor("#F4F4F4");
    private static final int RED_BG = Color.parseColor("#FBEAEA");
    private static final int AMBER_BG = Color.parseColor("#FFF5DD");
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private LinearLayout root;
    private String ringingSlot;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Notifier.createChannels(this);
        Scheduler.scheduleDaily(this);
        handleRinging(getIntent());
        askPermissions();

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.WHITE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, dp(24), pad, dp(32));
        sv.addView(root);
        setContentView(sv);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleRinging(intent);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    /** When opened from an alarm on the lock screen, show over it and turn the screen on. */
    private void handleRinging(Intent i) {
        ringingSlot = i != null ? i.getStringExtra(EXTRA_RINGING) : null;
        if (ringingSlot != null && Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
    }

    private void askPermissions() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    // ------------------------------------------------------------------ screen

    private void render() {
        root.removeAllViews();
        LocalDate today = LocalDate.now();

        TextView title = text("Skin Routine", 26, true, GREEN);
        root.addView(title);
        String sub;
        long idx = Plan.dayIndex(this, today);
        if (idx < 0) sub = "Starts " + Store.startDate(this).format(DAY_FMT);
        else if (Plan.isMaintenance(this, today)) sub = today.format(DAY_FMT) + " · Maintenance";
        else sub = today.format(DAY_FMT) + " · Week " + Plan.week(this, today) + " of 8 · Day " + (idx + 1);
        root.addView(text(sub, 15, false, Color.DKGRAY));
        space(12);

        String banner = Plan.banner(this, today);
        if (banner != null) {
            TextView bt = text(banner, 14, false, Color.parseColor("#5A4300"));
            card(AMBER_BG).addView(bt);
            space(10);
        }

        routineCard(today, Store.MORNING);
        space(10);
        routineCard(today, Store.NIGHT);
        space(10);
        notesCard(today);
        space(10);
        progressCard(today);
        space(10);
        weekCard(today);
        space(14);

        LinearLayout row = hRow();
        row.addView(button("History", GREY_BG, Color.BLACK, v -> showHistory()), weight());
        row.addView(button("Settings", GREY_BG, Color.BLACK, v -> showSettings()), weight());
        root.addView(row);
        space(8);
        LinearLayout row2 = hRow();
        row2.addView(button("Test alarm", GREY_BG, Color.BLACK, v -> {
            Notifier.showRoutine(this, LocalDate.now(), Store.NIGHT);
            toast("Test alarm sent. Answer it from the notification.");
        }), weight());
        root.addView(row2);
    }

    private void routineCard(LocalDate d, String slot) {
        boolean morning = Store.MORNING.equals(slot);
        String status = Store.status(this, d, slot);
        int bg = Store.DONE.equals(status) ? GREEN_BG : Store.SKIP.equals(status) ? RED_BG : GREY_BG;
        LinearLayout c = card(bg);

        String head = (morning ? "☀️  Morning" : "🌙  Night") + "  ·  " + fmt12(Store.hour(this, slot), Store.minute(this, slot));
        if (slot.equals(ringingSlot) && !Store.isClosed(this, d, slot)) head += "  ·  ⏰ now";
        c.addView(text(head, 17, true, Color.BLACK));
        c.addView(text(morning ? Plan.morningTask(this, d) : Plan.nightTask(this, d), 16, false, Color.BLACK));
        c.addView(text(morning ? Plan.morningTip(this, d) : Plan.nightTip(this, d), 13, false, Color.GRAY));

        String st;
        if (Store.DONE.equals(status)) st = "✓ Applied";
        else if (Store.SKIP.equals(status)) st = "✕ Skipped today";
        else if (Store.LATER.equals(status)) {
            long at = Store.snoozeAt(this, d, slot);
            st = "⏰ Reminding again at " + clock(at);
        } else st = "Not done yet";
        TextView stv = text(st, 14, true, Store.SKIP.equals(status) ? Color.parseColor("#AA3333") : GREEN);
        stv.setPadding(0, dp(6), 0, dp(6));
        c.addView(stv);

        if (!morning && Store.DONE.equals(status)) {
            long wash = Store.washOffAt(this, d);
            if (wash > System.currentTimeMillis()) {
                c.addView(text("🚿 Wash-off reminder at " + clock(wash), 14, false, Color.BLACK));
                c.addView(button("I washed it off", Color.WHITE, GREEN, v -> {
                    Scheduler.cancelWashOff(this, d);
                    Notifier.cancelWash(this);
                    render();
                }));
            }
        }

        LinearLayout row = hRow();
        if (!Store.DONE.equals(status)) {
            row.addView(button("✓ Applied", GREEN, Color.WHITE, v -> {
                AlarmReceiver.markDone(this, d, slot);
                if (!morning && Plan.washOffMinutes(this, d) > 0) {
                    toast("Nice. I'll remind you to wash it off in 1 hour.");
                }
                render();
            }), weight());
        }
        row.addView(button("Later", Color.WHITE, Color.BLACK, v -> askLater(d, slot)), weight());
        if (!Store.SKIP.equals(status)) {
            row.addView(button("Skip", Color.WHITE, Color.BLACK, v -> {
                Notifier.cancel(this, slot);
                Scheduler.cancelSnooze(this, slot);
                Store.setStatus(this, d, slot, Store.SKIP);
                render();
            }), weight());
        } else {
            row.addView(button("Undo", Color.WHITE, Color.BLACK, v -> {
                Store.setStatus(this, d, slot, null);
                render();
            }), weight());
        }
        c.addView(row);
    }

    private void askLater(LocalDate d, String slot) {
        String[] labels = {"In 15 minutes", "In 30 minutes", "In 1 hour", "In 2 hours"};
        int[] mins = {15, 30, 60, 120};
        new AlertDialog.Builder(this)
                .setTitle("Remind me again")
                .setItems(labels, (dlg, which) -> {
                    Notifier.cancel(this, slot);
                    Scheduler.snooze(this, d, slot, mins[which]);
                    toast("OK, " + labels[which].toLowerCase(Locale.ENGLISH) + ".");
                    render();
                })
                .show();
    }

    private void notesCard(LocalDate d) {
        LinearLayout c = card(GREY_BG);
        c.addView(text("📝  How's your skin today?", 16, true, Color.BLACK));
        EditText et = new EditText(this);
        et.setHint("Dryness, new pimples, stinging, oiliness…");
        et.setText(Store.note(this, d));
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        et.setMinLines(2);
        c.addView(et);
        c.addView(button("Save note", GREEN, Color.WHITE, v -> {
            Store.setNote(this, d, et.getText().toString().trim());
            toast("Saved.");
        }));
    }

    private void progressCard(LocalDate today) {
        LinearLayout c = card(GREY_BG);
        c.addView(text("📈  Progress", 16, true, Color.BLACK));
        LocalDate start = Store.startDate(this);
        int mDone = 0, nDone = 0, skipped = 0, days = 0;
        for (LocalDate d = start; !d.isAfter(today) && days < Plan.TOTAL_DAYS; d = d.plusDays(1), days++) {
            if (Store.DONE.equals(Store.status(this, d, Store.MORNING))) mDone++;
            if (Store.DONE.equals(Store.status(this, d, Store.NIGHT))) nDone++;
            if (Store.SKIP.equals(Store.status(this, d, Store.MORNING))) skipped++;
            if (Store.SKIP.equals(Store.status(this, d, Store.NIGHT))) skipped++;
        }
        int gelDone = 0, gelTotal = 0;
        for (LocalDate d = start; !d.isAfter(today) && d.isBefore(start.plusDays(Plan.TOTAL_DAYS)); d = d.plusDays(1)) {
            if (Plan.washOffMinutes(this, d) > 0) {
                gelTotal++;
                if (Store.DONE.equals(Store.status(this, d, Store.NIGHT))) gelDone++;
            }
        }
        c.addView(text("🔥 Streak: " + streak(today) + " days (both routines done)", 14, false, Color.BLACK));
        c.addView(text("☀️ Mornings: " + mDone + " / " + Plan.TOTAL_DAYS, 14, false, Color.BLACK));
        c.addView(text("🌙 Nights: " + nDone + " / " + Plan.TOTAL_DAYS, 14, false, Color.BLACK));
        c.addView(text("🧴 B-Diff A nights so far: " + gelDone + " / " + gelTotal, 14, false, Color.BLACK));
        c.addView(text("✕ Skipped: " + skipped, 14, false, Color.BLACK));
        if (gelTotal >= 3 && gelDone * 3 < gelTotal * 2) {
            c.addView(text("Heads-up: you've missed over a third of gel nights. The gel only works if it's used regularly.",
                    13, false, Color.parseColor("#AA3333")));
        }
    }

    private int streak(LocalDate today) {
        int s = 0;
        LocalDate d = today;
        // Today counts only once both are done; otherwise start from yesterday.
        if (!(Store.DONE.equals(Store.status(this, d, Store.MORNING))
                && Store.DONE.equals(Store.status(this, d, Store.NIGHT)))) d = d.minusDays(1);
        while (!d.isBefore(Store.startDate(this))
                && Store.DONE.equals(Store.status(this, d, Store.MORNING))
                && Store.DONE.equals(Store.status(this, d, Store.NIGHT))) {
            s++;
            d = d.minusDays(1);
        }
        return s;
    }

    private void weekCard(LocalDate today) {
        LinearLayout c = card(GREY_BG);
        c.addView(text("🗓  This week", 16, true, Color.BLACK));
        LocalDate mon = today.with(DayOfWeek.MONDAY);
        LinearLayout row = hRow();
        for (int i = 0; i < 7; i++) {
            LocalDate d = mon.plusDays(i);
            String label = d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH).substring(0, 2)
                    + "\n" + mark(d, Store.MORNING) + "\n" + mark(d, Store.NIGHT);
            TextView t = text(label, 14, d.equals(today), d.equals(today) ? GREEN : Color.BLACK);
            t.setGravity(Gravity.CENTER);
            row.addView(t, weight());
        }
        c.addView(row);
        c.addView(text("Top row = morning, bottom row = night", 12, false, Color.GRAY));
    }

    private String mark(LocalDate d, String slot) {
        String s = Store.status(this, d, slot);
        if (Store.DONE.equals(s)) return "✅";
        if (Store.SKIP.equals(s)) return "❌";
        if (d.isAfter(LocalDate.now())) return "·";
        return "○";
    }

    // ---------------------------------------------------------------- history

    private void showHistory() {
        String log = buildLog();
        TextView tv = text(log, 14, false, Color.BLACK);
        tv.setPadding(dp(20), dp(10), dp(20), dp(10));
        tv.setTextIsSelectable(true);
        ScrollView sv = new ScrollView(this);
        sv.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle("History")
                .setView(sv)
                .setPositiveButton("Share", (d, w) -> {
                    Intent send = new Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_SUBJECT, "Skin routine log")
                            .putExtra(Intent.EXTRA_TEXT, log);
                    startActivity(Intent.createChooser(send, "Share log"));
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private String buildLog() {
        StringBuilder sb = new StringBuilder();
        LocalDate start = Store.startDate(this);
        for (LocalDate d = LocalDate.now(); !d.isBefore(start); d = d.minusDays(1)) {
            sb.append(d.format(DAY_FMT))
                    .append("  AM ").append(word(Store.status(this, d, Store.MORNING)))
                    .append("  PM ").append(word(Store.status(this, d, Store.NIGHT)))
                    .append("  (").append(Plan.nightTask(this, d)).append(")");
            String note = Store.note(this, d);
            if (!note.isEmpty()) sb.append("\n   📝 ").append(note);
            sb.append("\n");
        }
        return sb.length() == 0 ? "Nothing logged yet." : sb.toString();
    }

    private static String word(String s) {
        if (Store.DONE.equals(s)) return "✓";
        if (Store.SKIP.equals(s)) return "✕";
        return "–";
    }

    // --------------------------------------------------------------- settings

    private void showSettings() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));

        AlertDialog[] dlg = new AlertDialog[1];
        box.addView(button("Morning alarm: " + fmt12(Store.hour(this, Store.MORNING), Store.minute(this, Store.MORNING)),
                GREY_BG, Color.BLACK, v -> pickTime(Store.MORNING, dlg[0])));
        box.addView(button("Night alarm: " + fmt12(Store.hour(this, Store.NIGHT), Store.minute(this, Store.NIGHT)),
                GREY_BG, Color.BLACK, v -> pickTime(Store.NIGHT, dlg[0])));
        box.addView(button("Plan start date: " + Store.startDate(this).format(DAY_FMT),
                GREY_BG, Color.BLACK, v -> pickStart(dlg[0])));

        CheckBox insistent = new CheckBox(this);
        insistent.setText("Keep ringing until I answer");
        insistent.setChecked(Store.insistent(this));
        insistent.setOnCheckedChangeListener((b, on) -> Store.setInsistent(this, on));
        box.addView(insistent);

        box.addView(text("If alarms arrive late, set this app's battery usage to \"Unrestricted\".",
                13, false, Color.GRAY));
        box.addView(button("Open battery & app settings", GREY_BG, Color.BLACK, v ->
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())))));
        if (Build.VERSION.SDK_INT >= 31
                && !getSystemService(AlarmManager.class).canScheduleExactAlarms()) {
            box.addView(button("Allow exact alarms", GREEN, Color.WHITE, v ->
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName())))));
        }

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        dlg[0] = new AlertDialog.Builder(this)
                .setTitle("Settings")
                .setView(sv)
                .setPositiveButton("Done", (d, w) -> render())
                .show();
    }

    private void pickTime(String slot, AlertDialog parent) {
        new TimePickerDialog(this, (tp, h, m) -> {
            Store.setTime(this, slot, h, m);
            Scheduler.scheduleDaily(this);
            if (parent != null) parent.dismiss();
            render();
            showSettings();
        }, Store.hour(this, slot), Store.minute(this, slot), false).show();
    }

    private void pickStart(AlertDialog parent) {
        LocalDate s = Store.startDate(this);
        new DatePickerDialog(this, (dp, y, mo, day) -> {
            Store.setStartDate(this, LocalDate.of(y, mo + 1, day));
            if (parent != null) parent.dismiss();
            render();
            showSettings();
        }, s.getYear(), s.getMonthValue() - 1, s.getDayOfMonth()).show();
    }

    // ----------------------------------------------------------------- helpers

    private String fmt12(int h, int m) {
        return java.time.LocalTime.of(h, m).format(TIME_FMT);
    }

    private String clock(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalTime().format(TIME_FMT);
    }

    private LinearLayout card(int bg) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable g = new GradientDrawable();
        g.setColor(bg);
        g.setCornerRadius(dp(14));
        c.setBackground(g);
        root.addView(c);
        return c;
    }

    private TextView text(String s, int sp, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(2), 0, dp(2));
        return t;
    }

    private Button button(String label, int bg, int fg, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setTextSize(15);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bg);
        g.setCornerRadius(dp(10));
        g.setStroke(dp(1), Color.parseColor("#DDDDDD"));
        b.setBackground(g);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        lp.setMargins(dp(3), dp(4), dp(3), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    private LinearLayout hRow() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(3), dp(4), dp(3), dp(4));
        return lp;
    }

    private void space(int dpH) {
        View v = new View(this);
        root.addView(v, new LinearLayout.LayoutParams(1, dp(dpH)));
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
