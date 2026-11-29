package ru.ct07.weather;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Будильник расписания, загрузка телефона, обновление приложения, смена времени. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (Sched.ALARM.equals(a)) {
            Sched.fetchWhenOnline(c);
        } else if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
            if (Prefs.hasCity(c) && Sched.stale(c)) Sched.fetchWhenOnline(c);
            Widget.updateAll(c);
        }
        Sched.schedule(c);
    }
}
