package ru.ct07.weather;

import android.os.Bundle;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;

/** Выбор города: поиск по названию (Open-Meteo) или список крупных городов. Без GPS. */
public class CityActivity extends Screen {
    EditText q;
    TextView status;
    int listStart;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        frame("Город");
        soft[0].setText("Найти");
        soft[1].setText("Выбрать");
        soft[2].setText("Назад");
        if (Prefs.hasCity(this)) titleRight.setText("сейчас: " + Prefs.city(this));

        q = new EditText(this);
        q.setHint("Название города");
        q.setSingleLine(true);
        q.setTextSize(13);
        q.setTextColor(Ui.TEXT);
        q.setHintTextColor(Ui.DIM);
        q.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        q.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int a, KeyEvent e) { search(); return true; }
        });
        list.addView(q);
        status = Ui.multi(Ui.text(this, "Наберите название и нажмите «Найти» или выберите из списка", 10, Ui.DIM));
        status.setPadding(Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2));
        list.addView(status);
        list.addView(caption("Крупные города"));
        listStart = list.getChildCount();
        for (final Object[] c : Api.CITIES) {
            final Api.Place p = new Api.Place();
            p.name = (String) c[0];
            p.lat = (Double) c[1];
            p.lon = (Double) c[2];
            p.region = "";
            list.addView(row(p.name, null, new View.OnClickListener() { public void onClick(View v) { pick(p); } }));
        }
        q.requestFocus();
    }

    @Override
    protected void onOptions() { search(); }

    @Override
    protected void onCenterSoft() {
        if (getCurrentFocus() == q) search(); else super.onCenterSoft();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (getCurrentFocus() == q && e.getAction() == KeyEvent.ACTION_UP
                && (e.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER || e.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
            search();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    void search() {
        final String s = q.getText().toString().trim();
        if (s.length() < 2) { status.setText("Нужно хотя бы 2 буквы"); return; }
        if (!Net.online(this)) { status.setText("Нет сети. Можно выбрать город из списка ниже."); return; }
        status.setText("Ищу «" + s + "»…");
        new Thread(new Runnable() {
            public void run() {
                List<Api.Place> r = null;
                String err = null;
                try { r = Api.search(s); } catch (Exception e) { err = e.getMessage(); }
                final List<Api.Place> fr = r;
                final String fe = err;
                runOnUiThread(new Runnable() { public void run() { show(fr, fe); } });
            }
        }).start();
    }

    void show(List<Api.Place> r, String err) {
        while (list.getChildCount() > listStart) list.removeViewAt(listStart);
        ((TextView) list.getChildAt(listStart - 1)).setText(err == null ? "НАЙДЕНО" : "КРУПНЫЕ ГОРОДА");
        if (err != null) { status.setText("Ошибка: " + err); return; }
        if (r.isEmpty()) { status.setText("Ничего не нашлось. Попробуйте иначе: «Нижний Новгород», «Тверь»"); return; }
        status.setText("Выберите стрелками и нажмите центр");
        for (final Api.Place p : r) {
            list.addView(row(p.name, p.region + String.format(Locale.US, "  %.2f, %.2f", p.lat, p.lon),
                    new View.OnClickListener() { public void onClick(View v) { pick(p); } }));
        }
        list.getChildAt(listStart).requestFocus();
    }

    void pick(Api.Place p) {
        Prefs.setCity(this, p.name, p.region, p.lat, p.lon);
        Widget.updateAll(this);
        setResult(RESULT_OK);
        finish();
    }
}
