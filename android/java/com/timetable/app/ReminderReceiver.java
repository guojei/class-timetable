package com.timetable.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getBooleanExtra("widget", false)) {
            ScheduleWidget.updateAll(context);
            return;
        }
        String title = intent.getStringExtra("title");
        String body = intent.getStringExtra("body");
        int id = intent.getIntExtra("id", 1000);
        if (title == null || title.length() == 0) title = "上课提醒";
        if (body == null) body = "";
        Notifier.show(context, title, body, id);
    }
}