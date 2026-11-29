package ru.ct07.weather;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;
import java.util.Locale;

/** Настройки: как часто обновлять, проверка новых версий. */
public class SettingsActivity extends Screen {
    static final String[] TIMES = {"Только вручную", "1 раз в сутки (06:30)", "2 раза в сутки (06:30 и 18:30)"};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        frame("Настройки");
        soft[0].setText("");
        soft[1].setText("Изменить");
        soft[2].setText("Назад");
        fill();
    }

    void fill() {
        View fv = getCurrentFocus();
        int idx = fv != null && fv.getParent() == list ? list.indexOfChild(fv) : -1;
        list.removeAllViews();
        list.addView(caption("Погода"));
        list.addView(row("Обновлять", TIMES[Prefs.times(this)], new View.OnClickListener() {
            public void onClick(View v) {
                Ui.dialog(SettingsActivity.this).setTitle("Обновлять").setSingleChoiceItems(TIMES, Prefs.times(SettingsActivity.this),
                        new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                Prefs.p(SettingsActivity.this).edit().putInt(Prefs.TIMES, w).apply();
                                Sched.schedule(SettingsActivity.this);
                                d.dismiss();
                                fill();
                            }
                        }).show();
            }
        }));
        long next = Prefs.p(this).getLong("next", 0);
        String n = Prefs.times(this) == 0 || !Prefs.hasCity(this) || next == 0 ? "не запланировано" : when(next);
        list.addView(row("Следующее обновление", n + "\nСистема может сдвинуть время, чтобы экономить батарею; без сети — подождёт её.", null));
        list.addView(caption("Приложение"));
        final boolean on = Prefs.updAuto(this);
        LinearLayout r = row("Искать новые версии", "раз в неделю на GitHub, только уведомление", new View.OnClickListener() {
            public void onClick(View v) {
                Prefs.p(SettingsActivity.this).edit().putBoolean(Prefs.UPD_AUTO, !on).apply();
                fill();
            }
        });
        TextView sw = Ui.bold(Ui.text(this, on ? "ВКЛ" : "ВЫКЛ", 10, on ? 0xFF000000 : Ui.DIM));
        sw.setPadding(Ui.dp(this, 5), Ui.dp(this, 1), Ui.dp(this, 5), Ui.dp(this, 1));
        sw.setBackground(Ui.round(on ? Ui.ACCENT : 0xFF2A2A2A, Ui.dp(this, 8)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 3);
        r.addView(sw, lp);
        list.addView(r);
        list.addView(row("Версия " + Updater.current(this), "проверить обновление сейчас", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new android.content.Intent(SettingsActivity.this, UpdateActivity.class)); }
        }));
        if (idx >= 0 && idx < list.getChildCount() && list.getChildAt(idx).isFocusable()) list.getChildAt(idx).requestFocus();
        else focusFirst();
    }

    static String when(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        Calendar now = Calendar.getInstance();
        String d = c.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) ? "сегодня" : "завтра";
        return String.format(Locale.US, "%s около %02d:%02d", d, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }
}
