package com.timetable.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

public class ReminderScheduler {

    public static final String PREF = "tt_prefs";
    private static final String KEY_JSON = "schedule_json";
    private static final String KEY_COUNT = "alarm_count";
    private static final String KEY_WIDGET_COUNT = "widget_alarm_count";
    private static final int BASE_CODE = 1000;
    private static final int WIDGET_BASE = 3000;
    private static final int MAX_ALARMS = 80;
    private static final int MAX_WIDGET_ALARMS = 60;

    public static void sync(Context ctx, String json) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        sp.edit().putString(KEY_JSON, json).apply();

        String timeline = "[]";
        try {
            JSONObject root = new JSONObject(json);
            JSONArray tl = root.optJSONArray("timeline");
            if (tl != null) timeline = tl.toString();
        } catch (Exception ignored) {
        }
        sp.edit().putString(ScheduleWidget.KEY_TIMELINE, timeline).apply();

        schedule(ctx, json);
        ScheduleWidget.updateAll(ctx);
    }

    public static void rescheduleFromPrefs(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        schedule(ctx, sp.getString(KEY_JSON, ""));
    }

    private static void fire(AlarmManager am, PendingIntent pi, long at, boolean exact) {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                if (exact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                }
            } else {
                if (exact) am.setExact(AlarmManager.RTC_WAKEUP, at, pi);
                else am.set(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException se) {
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } catch (Exception ignored) {
            }
        }
    }

    public static void schedule(Context ctx, String json) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        SharedPreferences sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        int old = sp.getInt(KEY_COUNT, 0);
        for (int i = 0; i < old; i++) {
            Intent it = new Intent(ctx, ReminderReceiver.class);
            int flags = PendingIntent.FLAG_NO_CREATE;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getBroadcast(ctx, BASE_CODE + i, it, flags);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }
        int oldW = sp.getInt(KEY_WIDGET_COUNT, 0);
        for (int i = 0; i < oldW; i++) {
            Intent it = new Intent(ctx, ReminderReceiver.class);
            int flags = PendingIntent.FLAG_NO_CREATE;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getBroadcast(ctx, WIDGET_BASE + i, it, flags);
            if (pi != null) {
                am.cancel(pi);
                pi.cancel();
            }
        }

        boolean exact = true;
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                exact = am.canScheduleExactAlarms();
            } catch (Exception e) {
                exact = false;
            }
        }

        int n = 0;
        long now = System.currentTimeMillis();
        JSONArray timeline = null;
        JSONArray reminders = null;
        try {
            JSONObject root = new JSONObject(json == null ? "" : json);
            reminders = root.optJSONArray("reminders");
            timeline = root.optJSONArray("timeline");
        } catch (Exception ignored) {
        }

        if (reminders != null) {
            for (int i = 0; i < reminders.length() && n < MAX_ALARMS; i++) {
                JSONObject o = reminders.optJSONObject(i);
                if (o == null) continue;
                long at = o.optLong("at", 0);
                if (at < now + 5000L) continue;
                Intent it = new Intent(ctx, ReminderReceiver.class);
                it.putExtra("title", o.optString("title", "上课提醒"));
                it.putExtra("body", o.optString("body", ""));
                it.putExtra("id", BASE_CODE + n);
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
                PendingIntent pi = PendingIntent.getBroadcast(ctx, BASE_CODE + n, it, flags);
                fire(am, pi, at, exact);
                n++;
            }
        }

        int wn = 0;
        if (timeline != null) {
            for (int i = 0; i < timeline.length() && wn < MAX_WIDGET_ALARMS; i++) {
                JSONObject o = timeline.optJSONObject(i);
                if (o == null) continue;
                long s = o.optLong("start", 0);
                long e = o.optLong("end", 0);
                long[] marks = new long[]{s + 1500L, e + 1500L};
                for (int k = 0; k < marks.length && wn < MAX_WIDGET_ALARMS; k++) {
                    long at = marks[k];
                    if (at < now + 2000L) continue;
                    Intent it = new Intent(ctx, ReminderReceiver.class);
                    it.putExtra("widget", true);
                    int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                    if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
                    PendingIntent pi = PendingIntent.getBroadcast(ctx, WIDGET_BASE + wn, it, flags);
                    fire(am, pi, at, exact);
                    wn++;
                }
            }
        }

        sp.edit().putInt(KEY_COUNT, n).apply();
        sp.edit().putInt(KEY_WIDGET_COUNT, wn).apply();
    }
}