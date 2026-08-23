package com.accountabillibuddy.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.Calendar;

public class ReminderScheduler {
    private static final String PREFS = "abb_prefs";

    public static void schedule(Context ctx, int hour, int minute) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putInt("rem_hour", hour).putInt("rem_min", minute).apply();

        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        if (c.getTimeInMillis() <= System.currentTimeMillis()) {
            c.add(Calendar.DAY_OF_YEAR, 1);
        }
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, c.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY, pending(ctx, 1001, false));

        /* second-chance evening nudge at 20:30 — the receiver skips it (and the
           morning one) whenever today's page is already stamped */
        if (hour < 20) {
            Calendar e = Calendar.getInstance();
            e.set(Calendar.HOUR_OF_DAY, 20);
            e.set(Calendar.MINUTE, 30);
            e.set(Calendar.SECOND, 0);
            if (e.getTimeInMillis() <= System.currentTimeMillis()) {
                e.add(Calendar.DAY_OF_YEAR, 1);
            }
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, e.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY, pending(ctx, 1002, true));
        }
    }

    public static void markDoneToday(Context ctx, String ymd) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString("done_ymd", ymd).apply();
    }

    public static void cancel(Context ctx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().remove("rem_hour").remove("rem_min").apply();
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pending(ctx, 1001, false));
        am.cancel(pending(ctx, 1002, true));
    }

    public static void restore(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int h = p.getInt("rem_hour", -1), m = p.getInt("rem_min", -1);
        if (h >= 0 && m >= 0) schedule(ctx, h, m);
    }

    private static PendingIntent pending(Context ctx, int code, boolean evening) {
        Intent i = new Intent(ctx, ReminderReceiver.class);
        i.putExtra("evening", evening);
        return PendingIntent.getBroadcast(ctx, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
