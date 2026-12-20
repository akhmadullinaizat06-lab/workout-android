package ru.akhmad.workout;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class RemindReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences p = context.getSharedPreferences("workout", Context.MODE_PRIVATE);
        if (!p.getBoolean("remOn", false)) return;
        Notifier.show(context, 1,
                "Время тренировки",
                "Открой Трекер и запиши сегодняшнюю тренировку");
    }
}
