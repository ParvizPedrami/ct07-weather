package ru.ct07.weather;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** Главный экран: сейчас, ближайшие часы, 7 дней. 0 — обновить, центр — подробно. */
public class MainActivity extends Screen {
    static final int REQ_CITY = 1;
    boolean loading;
    int focusIdx = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        frame("Погода");
        soft[0].setText("Меню");
        soft[1].setText("Подробно");
        soft[2].setText("Назад");
        Sched.schedule(this);
        if (!Prefs.hasCity(this) && b == null) {
            startActivityForResult(new Intent(this, CityActivity.class), REQ_CITY);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
        // Открыли экран, а данные старше 3 часов — обновляем сразу (это действие человека, не фон).
        long f = Prefs.p(this).getLong(Prefs.FETCHED, 0);
        if (Prefs.hasCity(this) && System.currentTimeMillis() - f > 3 * 3600000L && Net.online(this)) refresh();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_CITY && res == RESULT_OK) {
            Sched.schedule(this);
            refresh();
        }
    }

    void refresh() {
        if (loading || !Prefs.hasCity(this)) return;
        if (!Net.online(this)) {
            Ui.toast(this, "Нет сети — обновлю, когда появится");
            Sched.fetchWhenOnline(this);
            return;
        }
        loading = true;
        titleRight.setText("обновляю…");
        new Thread(new Runnable() {
            public void run() {
                String err = null;
                try { Api.fetch(MainActivity.this); } catch (Exception e) { err = e.getMessage(); }
                final String fe = err;
                runOnUiThread(new Runnable() {
                    public void run() {
                        loading = false;
                        if (fe != null) Ui.toast(MainActivity.this, "Не удалось: " + fe);
                        FetchJob.notifyChanged(MainActivity.this);
                        if (!isFinishing()) build();
                    }
                });
            }
        }).start();
    }

    void build() {
        View fv = getCurrentFocus();
        if (fv != null && fv.getParent() == list) focusIdx = list.indexOfChild(fv);
        list.removeAllViews();
        if (!Prefs.hasCity(this)) {
            title.setText("Погода");
            titleRight.setText("");
            list.addView(row("Выбрать город", "прогноз Open-Meteo, 2 раза в сутки", new View.OnClickListener() {
                public void onClick(View v) { startActivityForResult(new Intent(MainActivity.this, CityActivity.class), REQ_CITY); }
            }));
            focusFirst();
            return;
        }
        title.setText(Prefs.city(this));
        final Forecast f = Forecast.load(this);
        long fetched = Prefs.p(this).getLong(Prefs.FETCHED, 0);
        titleRight.setText(loading ? "обновляю…" : Forecast.age(fetched));
        String err = Prefs.p(this).getString(Prefs.ERROR, null);
        if (f == null) {
            list.addView(row(loading ? "Загрузка…" : "Нет данных",
                    err != null ? "ошибка: " + err + "\n0 — повторить" : "0 — обновить", new View.OnClickListener() {
                        public void onClick(View v) { refresh(); }
                    }));
            focusFirst();
            return;
        }
        list.addView(nowBlock(f));
        if (err != null && Sched.stale(this)) {
            TextView w = Ui.multi(Ui.text(this, "Не обновилось: " + err, 10, Ui.WARN));
            w.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), Ui.dp(this, 3));
            list.addView(w);
        }
        list.addView(hoursRow(f));
        for (int i = 0; i < f.days.length; i++) list.addView(dayRow(f, i));
        TextView src = Ui.text(this, "Данные: Open-Meteo.com (CC BY 4.0)", 9, 0xFF5A5A5A);
        src.setGravity(Gravity.CENTER);
        src.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 2));
        list.addView(src);
        if (focusIdx >= 0 && focusIdx < list.getChildCount() && list.getChildAt(focusIdx).isFocusable())
            list.getChildAt(focusIdx).requestFocus();
        else focusFirst();
    }

    View nowBlock(final Forecast f) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 5));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView ic = new ImageView(this);
        ic.setImageResource(Wmo.icon(f.now.code, f.now.day));
        top.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 50), Ui.dp(this, 50)));
        TextView t = Ui.text(this, Wmo.temp(f.now.temp), 36, 0xFFFFFFFF);
        t.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
        top.addView(t);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView cond = Ui.text(this, Wmo.text(f.now.code), 13, Ui.TEXT);
        cond.setSingleLine(false);
        cond.setMaxLines(2);
        col.addView(cond);
        Forecast.Day d = f.today();
        if (d != null) {
            TextView mm = Ui.text(this, "днём " + Wmo.temp(d.max) + ", ночью " + Wmo.temp(d.min), 10, Ui.DIM);
            mm.setPadding(0, Ui.dp(this, 3), 0, 0);
            col.addView(mm);
        }
        top.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        b.addView(top);
        String line = f.now.measured
                ? String.format(Locale.US, "ощущается %s · %s %d м/с · %d%% · %d мм",
                        Wmo.temp(f.now.feels), Wmo.wind(f.now.windDir), Math.round(f.now.wind), f.now.humidity,
                        Math.round(f.now.pressureMm))
                : "по прогнозу на " + f.hhmm(f.now.time);
        TextView l = Ui.text(this, line, 10, Ui.DIM);
        l.setPadding(0, Ui.dp(this, 3), 0, 0);
        b.addView(l);
        Ui.clickable(this, b, new View.OnClickListener() {
            public void onClick(View v) { nowDetails(f); }
        });
        return b;
    }

    View hoursRow(final Forecast f) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setPadding(Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 4));
        long now = System.currentTimeMillis();
        int start = 0;
        while (start < f.hours.length && f.hours[start].time < now - 1800000L) start++;
        int n = 0;
        for (int i = start + 1; i < f.hours.length && n < 6; i += 3, n++) {
            Forecast.Hour h = f.hours[i];
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.addView(Ui.text(this, f.hhmm(h.time), 9, Ui.DIM));
            ImageView ic = new ImageView(this);
            ic.setImageResource(Wmo.icon(h.code, h.day));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20));
            lp.topMargin = lp.bottomMargin = Ui.dp(this, 2);
            c.addView(ic, lp);
            c.addView(Ui.text(this, Wmo.temp(h.temp), 11, Ui.TEXT));
            r.addView(c, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        Ui.clickable(this, r, new View.OnClickListener() {
            public void onClick(View v) { hoursDetails(f); }
        });
        return r;
    }

    View dayRow(final Forecast f, final int i) {
        Forecast.Day d = f.days[i];
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(this, 6), Ui.dp(this, 3), Ui.dp(this, 6), Ui.dp(this, 3));
        TextView name = Ui.text(this, f.dayName(i), 12, i == 0 ? Ui.ACCENT : Ui.TEXT);
        r.addView(name, new LinearLayout.LayoutParams(Ui.dp(this, 62), ViewGroup.LayoutParams.WRAP_CONTENT));
        ImageView ic = new ImageView(this);
        ic.setImageResource(Wmo.icon(d.code, true));
        r.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
        TextView pop = Ui.text(this, d.pop >= 20 ? d.pop + "%" : "", 10, Ui.COLD);
        pop.setGravity(Gravity.END);
        r.addView(pop, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView mx = Ui.text(this, Wmo.temp(d.max), 12, Ui.TEXT);
        mx.setGravity(Gravity.END);
        r.addView(mx, new LinearLayout.LayoutParams(Ui.dp(this, 38), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView mn = Ui.text(this, Wmo.temp(d.min), 12, Ui.DIM);
        mn.setGravity(Gravity.END);
        r.addView(mn, new LinearLayout.LayoutParams(Ui.dp(this, 34), ViewGroup.LayoutParams.WRAP_CONTENT));
        Ui.clickable(this, r, new View.OnClickListener() {
            public void onClick(View v) { dayDetails(f, i); }
        });
        return r;
    }

    void nowDetails(Forecast f) {
        StringBuilder s = new StringBuilder();
        s.append(Wmo.text(f.now.code)).append(", ").append(Wmo.temp(f.now.temp)).append('\n');
        if (f.now.measured) {
            s.append("Ощущается как ").append(Wmo.temp(f.now.feels)).append('\n');
            s.append("Ветер ").append(Wmo.wind(f.now.windDir)).append(' ').append(Math.round(f.now.wind))
                    .append(" м/с, порывы до ").append(Math.round(f.now.gust)).append(" м/с\n");
            s.append("Влажность ").append(f.now.humidity).append("%\n");
            s.append("Давление ").append(Math.round(f.now.pressureMm)).append(" мм рт. ст.\n");
            if (f.now.precip > 0) s.append("Осадки ").append(String.format(Locale.US, "%.1f", f.now.precip)).append(" мм/ч\n");
            s.append("Данные на ").append(f.hhmm(f.now.time));
        } else {
            s.append("Прогноз на ").append(f.hhmm(f.now.time)).append(" (последнее обновление давно)");
        }
        Forecast.Day d = f.today();
        if (d != null) s.append("\nВосход ").append(f.hhmm(d.sunrise)).append(", закат ").append(f.hhmm(d.sunset));
        info("Сейчас", s.toString());
    }

    void hoursDetails(Forecast f) {
        StringBuilder s = new StringBuilder();
        long now = System.currentTimeMillis();
        for (Forecast.Hour h : f.hours) {
            if (h.time < now - 1800000L) continue;
            if (s.length() > 0) s.append('\n');
            s.append(f.hhmm(h.time)).append("   ").append(Wmo.temp(h.temp)).append("   ").append(Wmo.text(h.code).toLowerCase());
            if (h.pop >= 20) s.append(", ").append(h.pop).append('%');
        }
        info("По часам", s.length() == 0 ? "Почасовой прогноз устарел, обновите (0)" : s.toString());
    }

    void dayDetails(Forecast f, int i) {
        Forecast.Day d = f.days[i];
        String s = Wmo.text(d.code) + "\nДнём " + Wmo.temp(d.max) + ", ночью " + Wmo.temp(d.min)
                + "\nОсадки " + String.format(Locale.US, "%.1f", d.rain) + " мм, вероятность " + d.pop + "%"
                + "\nВетер до " + Math.round(d.wind) + " м/с"
                + "\nВосход " + f.hhmm(d.sunrise) + ", закат " + f.hhmm(d.sunset);
        info(f.dayLong(d.date) + ", " + f.dateLong(d.date), s);
    }

    void info(String t, String body) {
        Ui.info(this, t, body);
    }

    @Override
    protected void onOptions() {
        final String[] items = {"Обновить сейчас (0)", "Сменить город", "Настройки", "Обновление приложения", "О программе"};
        Ui.menu(this, "Меню", items, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w == 0) refresh();
                else if (w == 1) startActivityForResult(new Intent(MainActivity.this, CityActivity.class), REQ_CITY);
                else if (w == 2) startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                else if (w == 3) startActivity(new Intent(MainActivity.this, UpdateActivity.class));
                else about();
            }
        });
    }

    void about() {
        info("Погода CT07 " + Updater.current(this),
                "Прогноз Open-Meteo.com, без ключей и учётных записей. Обновляется 2 раза в сутки (около 06:30 и 18:30), "
                        + "когда есть сеть; один запрос — около 5 КБ. Город выбирается вручную, GPS не нужен.\n\n"
                        + "Клавиши: стрелки — выбор, центр — подробно, 0 — обновить, Меню — меню.\n\n"
                        + "Код и обновления: github.com/" + Updater.REPO);
    }

    @Override
    public boolean onKeyUp(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_0) { refresh(); return true; }
        return super.onKeyUp(code, e);
    }
}
