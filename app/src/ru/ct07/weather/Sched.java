package ru.ct07.weather;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import java.util.Calendar;

/**
 * Экономное расписание: неточный будильник в 06:30 и 18:30 (система может сдвинуть его,
 * чтобы разбудить телефон вместе с другими), он ставит задачу JobScheduler «когда будет сеть».
 * Постоянной службы нет, между обновлениями приложение не работает вовсе.
 */
public final class Sched {
    private Sched() {}

    static final String ALARM = "ru.ct07.weather.ALARM";
    static final int JOB_ID = 7001;
    static final int[][] SLOTS = {{6, 30}, {18, 30}};

    public static long next(int times, long now) {
        Calendar c = Calendar.getInstance();
        long best = Long.MAX_VALUE;
        for (int i = 0; i < times && i < SLOTS.length; i++) {
            c.setTimeInMillis(now);
            c.set(Calendar.HOUR_OF_DAY, SLOTS[i][0]);
            c.set(Calendar.MINUTE, SLOTS[i][1]);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            if (c.getTimeInMillis() <= now + 60000L) c.add(Calendar.DAY_OF_YEAR, 1);
            best = Math.min(best, c.getTimeInMillis());
        }
        return best;
    }

    static PendingIntent alarmIntent(Context c) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ALARM);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Ставит (или снимает) будильник по настройке. */
    public static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = alarmIntent(c);
        int times = Prefs.times(c);
        if (times <= 0 || !Prefs.hasCity(c)) {
            am.cancel(pi);
            return;
        }
        long t = next(times, System.currentTimeMillis());
        am.set(AlarmManager.RTC, t, pi); // RTC без _WAKEUP: не будим телефон ради погоды, сработает при пробуждении
        Prefs.p(c).edit().putLong("next", t).apply();
    }

    /** Загрузка в фоне, как только будет любая сеть. */
    public static void fetchWhenOnline(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        JobInfo j = new JobInfo.Builder(JOB_ID, new ComponentName(c, FetchJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setBackoffCriteria(15 * 60000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .setPersisted(true)
                .build();
        js.schedule(j);
    }

    /** Данные старше, чем должны быть по расписанию (пропущено обновление). */
    public static boolean stale(Context c) {
        int times = Prefs.times(c);
        if (times <= 0) return false;
        long f = Prefs.p(c).getLong(Prefs.FETCHED, 0);
        long period = times >= 2 ? 13 * 3600000L : 25 * 3600000L;
        return System.currentTimeMillis() - f > period;
    }
}
