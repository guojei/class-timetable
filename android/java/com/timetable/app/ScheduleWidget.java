package com.timetable.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ScheduleWidget extends AppWidgetProvider {

    public static final String KEY_TIMELINE = "widget_timeline";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        updateAll(context);
    }

    @Override
    public void onEnabled(Context context) {
        updateAll(context);
    }

    public static void updateAll(Context ctx) {
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
            ComponentName cn = new ComponentName(ctx, ScheduleWidget.class);
            int[] ids = mgr.getAppWidgetIds(cn);
            if (ids == null || ids.length == 0) return;
            RemoteViews rv = build(ctx);
            for (int id : ids) {
                mgr.updateAppWidget(id, rv);
            }
        } catch (Exception ignored) {
        }
    }

    private static String fmtTime(long ts) {
        return new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(ts));
    }

    private static String dayLabel(long ts, long now) {
        Calendar a = Calendar.getInstance();
        Calendar b = Calendar.getInstance();
        a.setTimeInMillis(ts);
        b.setTimeInMillis(now);
        if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR)) {
            int diff = a.get(Calendar.DAY_OF_YEAR) - b.get(Calendar.DAY_OF_YEAR);
            if (diff == 0) return "今天";
            if (diff == 1) return "明天";
        }
        String[] w = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
        return w[a.get(Calendar.DAY_OF_WEEK) - 1];
    }

    private static String humanLeft(long ms, boolean inClass) {
        long min = Math.max(1, ms / 60000);
        String tail = inClass ? "后下课" : "后上课";
        if (ms < 3600000) return min + " 分钟" + tail;
        if (ms < 86400000) return (ms / 3600000) + " 小时 " + ((ms % 3600000) / 60000) + " 分" + tail;
        return ((ms + 86399999) / 86400000) + " 天后上课";
    }

    static RemoteViews build(Context ctx) {
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_schedule);
        SharedPreferences sp = ctx.getSharedPreferences(ReminderScheduler.PREF, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();

        JSONObject cur = null, next = null;
        long nextStart = Long.MAX_VALUE;
        try {
            JSONArray arr = new JSONArray(sp.getString(KEY_TIMELINE, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                long s = o.optLong("start", 0);
                long e = o.optLong("end", 0);
                if (now >= s && now < e) {
                    cur = o;
                    break;
                }
                if (s > now && s < nextStart) {
                    nextStart = s;
                    next = o;
                }
            }
        } catch (Exception ignored) {
        }

        String label, name, when, unit = "";
        long target = 0;
        boolean inClass = false;

        if (cur != null) {
            inClass = true;
            label = "正在上课 · 今天";
            name = cur.optString("name", "上课中");
            when = fmtTime(cur.optLong("start")) + "-" + fmtTime(cur.optLong("end"));
            String loc = cur.optString("loc", "");
            if (loc.length() > 0) when += " · " + loc;
            unit = "距下课";
            target = cur.optLong("end");
        } else if (next != null) {
            label = "下一节课 · " + dayLabel(nextStart, now);
            name = next.optString("name", "课程");
            when = fmtTime(nextStart) + "-" + fmtTime(next.optLong("end"));
            String loc = next.optString("loc", "");
            if (loc.length() > 0) when += " · " + loc;
            unit = "距上课";
            target = nextStart;
        } else {
            label = "课表通";
            name = "近期没有课程";
            when = "打开 App 添加课程";
            target = 0;
        }

        rv.setTextViewText(R.id.w_label, label);
        rv.setTextViewText(R.id.w_name, name);
        rv.setTextViewText(R.id.w_when, when);
        rv.setTextViewText(R.id.w_unit, unit);

        long remain = target > 0 ? Math.max(0, target - now) : 0;
        boolean chrono = target > 0 && remain <= 12L * 3600L * 1000L && Build.VERSION.SDK_INT >= 24;
        if (chrono) {
            rv.setViewVisibility(R.id.w_timer, View.VISIBLE);
            rv.setViewVisibility(R.id.w_far, View.GONE);
            rv.setViewVisibility(R.id.w_unit, View.VISIBLE);
            rv.setChronometerCountDown(R.id.w_timer, true);
            rv.setChronometer(R.id.w_timer, SystemClock.elapsedRealtime() + remain, "%s", true);
        } else {
            rv.setViewVisibility(R.id.w_timer, View.GONE);
            if (target > 0) {
                rv.setViewVisibility(R.id.w_far, View.VISIBLE);
                rv.setTextViewText(R.id.w_far, humanLeft(remain, inClass));
                rv.setViewVisibility(R.id.w_unit, View.GONE);
            } else {
                rv.setViewVisibility(R.id.w_far, View.GONE);
                rv.setViewVisibility(R.id.w_unit, View.GONE);
            }
        }

        Intent it = new Intent(ctx, MainActivity.class);
        it.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(ctx, 0, it, flags);
        rv.setOnClickPendingIntent(R.id.widget_root, pi);
        return rv;
    }
}