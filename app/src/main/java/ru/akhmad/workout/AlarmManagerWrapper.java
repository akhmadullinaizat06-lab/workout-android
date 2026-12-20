package ru.akhmad.workout;

import android.app.AlarmManager;

public class AlarmManagerWrapper {
    public static void cancel(android.content.Context c, android.app.PendingIntent pi) {
        AlarmManager am = (AlarmManager) c.getSystemService(android.content.Context.ALARM_SERVICE);
        if (am != null) am.cancel(pi);
    }
}
