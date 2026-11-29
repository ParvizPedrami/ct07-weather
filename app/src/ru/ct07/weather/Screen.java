package ru.ct07.weather;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Каркас экрана: заголовок, прокручиваемый список, строка софт-клавиш.
 * Левая софт (MENU) — меню, центр — действие выбранной строки, правая софт (BACK) — назад.
 * Всё то же самое нажимается мышью: подписи софт-клавиш — кнопки.
 */
public abstract class Screen extends Activity {
    protected LinearLayout list, header;
    protected ScrollView scroll;
    protected TextView title, titleRight;
    protected final TextView[] soft = new TextView[3];

    @Override
    protected void attachBaseContext(Context base) { super.attachBaseContext(Ui.wrap(base)); }

    protected void frame(String t) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(0xFF000000);
        header.setPadding(Ui.dp(this, 8), Ui.dp(this, 5), Ui.dp(this, 8), Ui.dp(this, 5));
        title = Ui.bold(Ui.text(this, t, 14, Ui.ACCENT));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        titleRight = Ui.text(this, "", 10, Ui.DIM);
        header.addView(titleRight);
        root.addView(header);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Ui.dp(this, 4), Ui.dp(this, 3), Ui.dp(this, 4), Ui.dp(this, 3));
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(Ui.softBar(this, soft));
        soft[0].setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onOptions(); } });
        soft[1].setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onCenterSoft(); } });
        soft[2].setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onBackPressed(); } });
        setContentView(root);
    }

    /** Строка: заголовок и подпись, выбирается клавишами и мышью. */
    protected LinearLayout row(String t, String sub, View.OnClickListener click) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(Ui.dp(this, 6), Ui.dp(this, 5), Ui.dp(this, 6), Ui.dp(this, 5));
        r.addView(Ui.text(this, t, 13, Ui.TEXT));
        if (sub != null && !sub.isEmpty()) {
            TextView s = Ui.multi(Ui.text(this, sub, 10, Ui.DIM));
            s.setPadding(0, Ui.dp(this, 2), 0, 0);
            r.addView(s);
        }
        if (click != null) Ui.clickable(this, r, click);
        return r;
    }

    protected TextView caption(String s) {
        TextView t = Ui.text(this, s.toUpperCase(), 10, Ui.DIM);
        t.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), 0, Ui.dp(this, 2));
        return t;
    }

    protected void focusFirst() {
        for (int i = 0; i < list.getChildCount(); i++) {
            View v = list.getChildAt(i);
            if (v.isFocusable()) { v.requestFocus(); return; }
        }
    }

    /** Левая софт-клавиша. */
    protected void onOptions() { }

    /** Подпись центра нажата мышью: действие выбранной строки. */
    protected void onCenterSoft() {
        View f = getCurrentFocus();
        if (f != null && f.isClickable()) f.performClick();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int c = e.getKeyCode();
        if (c == KeyEvent.KEYCODE_MENU || c == KeyEvent.KEYCODE_SOFT_LEFT) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) onOptions();
            return true;
        }
        if (c == KeyEvent.KEYCODE_SOFT_RIGHT) {
            if (e.getAction() == KeyEvent.ACTION_UP) onBackPressed();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
}
