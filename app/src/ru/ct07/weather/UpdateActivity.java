package ru.ct07.weather;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import java.io.File;
import java.util.Locale;

/** Обновление с GitHub: проверить → скачать и проверить подпись → установить. */
public class UpdateActivity extends Screen {
    TextView state;
    Updater.Release rel;
    boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        frame("Обновление");
        titleRight.setText("версия " + Updater.current(this));
        soft[0].setText("");
        soft[1].setText("Выбрать");
        soft[2].setText("Назад");
        state = Ui.multi(Ui.text(this, "", 12, Ui.TEXT));
        state.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        fill();
        check();
    }

    void fill() {
        list.removeAllViews();
        list.addView(state);
        if (rel != null && Updater.newer(this, rel)) {
            list.addView(row("Скачать и установить " + rel.version,
                    String.format(Locale.US, "%d КБ, проверка подписи перед установкой", Math.max(1, rel.size / 1024)),
                    new View.OnClickListener() { public void onClick(View v) { download(); } }));
            if (rel.notes != null && !rel.notes.isEmpty()) {
                list.addView(caption("Что нового"));
                TextView n = Ui.multi(Ui.text(this, rel.notes.length() > 1500 ? rel.notes.substring(0, 1500) + "…" : rel.notes, 11, Ui.DIM));
                n.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), Ui.dp(this, 4));
                list.addView(n);
            }
        }
        list.addView(row("Проверить ещё раз", "github.com/" + Updater.REPO, new View.OnClickListener() {
            public void onClick(View v) { check(); }
        }));
        list.addView(row("Открыть страницу релизов", "в браузере", new View.OnClickListener() {
            public void onClick(View v) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Updater.PAGE))); }
                catch (Exception e) { Ui.toast(UpdateActivity.this, "Нет браузера"); }
            }
        }));
        focusFirst();
    }

    void check() {
        if (busy) return;
        if (!Net.online(this)) { state.setText("Нет сети"); return; }
        busy = true;
        state.setText("Проверяю GitHub…");
        new Thread(new Runnable() {
            public void run() {
                Updater.Release r = null;
                String err = null;
                try { r = Updater.latest(); } catch (Exception e) { err = e.getMessage(); }
                Prefs.p(UpdateActivity.this).edit().putLong(Prefs.UPD_CHECKED, System.currentTimeMillis()).apply();
                final Updater.Release fr = r;
                final String fe = err;
                runOnUiThread(new Runnable() {
                    public void run() {
                        busy = false;
                        rel = fr;
                        if (fe != null) state.setText("Не удалось проверить: " + fe);
                        else if (fr == null) state.setText("На GitHub ещё нет выпусков.");
                        else if (Updater.newer(UpdateActivity.this, fr)) state.setText("Есть новая версия " + fr.version + " (у вас " + Updater.current(UpdateActivity.this) + ")");
                        else state.setText("У вас последняя версия " + Updater.current(UpdateActivity.this));
                        fill();
                    }
                });
            }
        }).start();
    }

    void download() {
        if (busy || rel == null) return;
        busy = true;
        state.setText("Скачиваю…");
        final Updater.Release r = rel;
        new Thread(new Runnable() {
            public void run() {
                String err = null;
                File f = null;
                try {
                    f = Updater.download(UpdateActivity.this, r, new Updater.Progress() {
                        long shown;
                        public void on(final long done, final long total) {
                            if (done - shown < 16384 && done != total) return;
                            shown = done;
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    state.setText(total > 0 ? "Скачиваю… " + (done * 100 / total) + "%" : "Скачиваю… " + done / 1024 + " КБ");
                                }
                            });
                        }
                    });
                } catch (Exception e) { err = e.getMessage(); }
                final String fe = err;
                final File ff = f;
                runOnUiThread(new Runnable() {
                    public void run() {
                        busy = false;
                        if (fe != null) { state.setText("Ошибка: " + fe); return; }
                        state.setText(Updater.canSilent(UpdateActivity.this)
                                ? "Подпись верна. Устанавливаю, приложение перезапустится…"
                                : "Подпись верна. Подтвердите установку в окне Android.");
                        try { Updater.install(UpdateActivity.this, ff); }
                        catch (Exception e) { state.setText("Установка не началась: " + e.getMessage()); }
                    }
                });
            }
        }).start();
    }
}
