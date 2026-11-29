package ru.ct07.weather;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Виджет главного экрана. Сам ничего не скачивает: только показывает сохранённый прогноз. */
public class Widget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        m.updateAppWidget(ids, views(c));
        Sched.schedule(c);
    }

    @Override
    public void onEnabled(Context c) {
        if (Prefs.hasCity(c) && Sched.stale(c)) Sched.fetchWhenOnline(c);
    }

    public static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        int[] ids = m.getAppWidgetIds(new ComponentName(c, Widget.class));
        if (ids != null && ids.length > 0) m.updateAppWidget(ids, views(c));
    }

    public static RemoteViews views(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT));
        Forecast f = Forecast.load(c);
        if (!Prefs.hasCity(c)) {
            v.setTextViewText(R.id.w_temp, "");
            v.setTextViewText(R.id.w_city, "Погода");
            v.setTextViewText(R.id.w_cond, "Выберите город");
            v.setTextViewText(R.id.w_sub, "нажмите, чтобы открыть");
            v.setImageViewResource(R.id.w_icon, R.drawable.w_partly);
            return v;
        }
        v.setTextViewText(R.id.w_city, Prefs.city(c));
        if (f == null) {
            v.setTextViewText(R.id.w_temp, "—");
            v.setTextViewText(R.id.w_cond, "Нет данных");
            v.setTextViewText(R.id.w_sub, Prefs.p(c).contains(Prefs.ERROR) ? "ждёт сети" : "загрузка…");
            v.setImageViewResource(R.id.w_icon, R.drawable.w_cloud);
            return v;
        }
        v.setImageViewResource(R.id.w_icon, Wmo.icon(f.now.code, f.now.day));
        v.setTextViewText(R.id.w_temp, Wmo.temp(f.now.temp));
        v.setTextViewText(R.id.w_cond, Wmo.text(f.now.code));
        Forecast.Day d = f.today();
        String sub = d == null ? "" : Wmo.temp(d.max) + " / " + Wmo.temp(d.min) + "  ·  ";
        v.setTextViewText(R.id.w_sub, sub + Forecast.age(Prefs.p(c).getLong(Prefs.FETCHED, 0)));
        return v;
    }
}
