package ru.ct07.weather;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Context;
import android.content.Intent;

/** Фоновая загрузка прогноза (и раз в неделю — проверка новой версии на GitHub). */
public class FetchJob extends JobService {
    @Override
    public boolean onStartJob(final JobParameters p) {
        final Context c = getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                boolean retry = false;
                try {
                    Api.fetch(c);
                    notifyChanged(c);
                } catch (Exception e) {
                    retry = Prefs.hasCity(c);
                    Widget.updateAll(c);
                }
                try { Updater.weeklyCheck(c); } catch (Exception ignored) { }
                jobFinished(p, retry);
            }
        }, "ct07-weather").start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters p) { return true; }

    /** Виджет, строка в лаунчере (по рассылке) и открытый экран узнают о новых данных. */
    public static void notifyChanged(Context c) {
        Widget.updateAll(c);
        c.getContentResolver().notifyChange(WeatherProvider.CURRENT, null);
        c.sendBroadcast(new Intent(WeatherProvider.ACTION_UPDATED));
    }
}
