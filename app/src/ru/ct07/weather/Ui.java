package ru.ct07.weather;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Тёмная тема как у CT07 Home и помощники для вёрстки кодом. */
public final class Ui {
    private Ui() {}

    public static final int BG = 0xFF050505;
    public static final int SURFACE = 0xFF141414;
    public static final int TEXT = 0xFFE8E8E8;
    public static final int DIM = 0xFF8A8A8A;
    public static final int ACCENT = 0xFF26C6B0;
    public static final int WARN = 0xFFFFB300;
    public static final int BAD = 0xFFFF7043;
    public static final int COLD = 0xFF4FC3F7;

    /**
     * Как Ui.wrap в CT07 Home: телефон 120 dpi и крупный системный шрифт (~1,3×) —
     * в своих экранах считаем не меньше 160 dpi и масштаб шрифта 1, иначе подписи не влезают.
     */
    public static Context wrap(Context base) {
        Configuration c = new Configuration(base.getResources().getConfiguration());
        boolean ch = false;
        if (c.fontScale != 1f) { c.fontScale = 1f; ch = true; }
        if (c.densityDpi > 0 && c.densityDpi < 160) {
            float k = 160f / c.densityDpi;
            c.screenWidthDp = Math.round(c.screenWidthDp / k);
            c.screenHeightDp = Math.round(c.screenHeightDp / k);
            c.smallestScreenWidthDp = Math.round(c.smallestScreenWidthDp / k);
            c.densityDpi = 160;
            ch = true;
        }
        return ch ? base.createConfigurationContext(c) : base;
    }

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static TextView text(Context c, CharSequence s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView bold(TextView t) { t.setTypeface(Typeface.DEFAULT_BOLD); return t; }

    public static TextView multi(TextView t) {
        t.setSingleLine(false);
        t.setEllipsize(null);
        t.setLineSpacing(0, 1.1f);
        return t;
    }

    public static GradientDrawable round(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(r);
        return g;
    }

    public static Drawable focusBg(Context c) {
        StateListDrawable s = new StateListDrawable();
        int sel = Color.argb(70, Color.red(ACCENT), Color.green(ACCENT), Color.blue(ACCENT));
        float r = dp(c, 5);
        s.addState(new int[]{android.R.attr.state_focused}, round(sel, r));
        s.addState(new int[]{android.R.attr.state_pressed}, round(sel, r));
        s.addState(new int[]{}, round(Color.TRANSPARENT, r));
        return s;
    }

    /** Делает строку выбираемой клавишами и мышью. */
    public static void clickable(Context c, View v, View.OnClickListener l) {
        v.setFocusable(true);
        v.setFocusableInTouchMode(false);
        v.setClickable(true);
        v.setBackground(focusBg(c));
        v.setOnClickListener(l);
    }

    /** Нижняя строка софт-клавиш «Меню | центр | Назад»; каждая подпись нажимается мышью. */
    public static LinearLayout softBar(Context c, TextView[] out) {
        LinearLayout bar = new LinearLayout(c);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(0xFF000000);
        int[] g = {Gravity.START, Gravity.CENTER_HORIZONTAL, Gravity.END};
        for (int i = 0; i < 3; i++) {
            TextView t = text(c, "", 13, i == 1 ? ACCENT : TEXT);
            if (i == 1) t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setGravity(g[i] | Gravity.CENTER_VERTICAL);
            t.setPadding(dp(c, 6), dp(c, 4), dp(c, 6), dp(c, 4));
            t.setClickable(true);
            t.setFocusable(false);
            bar.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            out[i] = t;
        }
        return bar;
    }

    public static AlertDialog.Builder dialog(Context c) {
        return new AlertDialog.Builder(c, AlertDialog.THEME_DEVICE_DEFAULT_DARK);
    }

    /** Компактный диалог для 240×320: заголовок 14sp и прокручиваемый текст 12sp. */
    public static android.app.AlertDialog info(Context c, String title, String body) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 2));
        l.addView(bold(multi(text(c, title, 14, TEXT))));
        TextView b = multi(text(c, body, 12, 0xFFC8C8C8));
        b.setPadding(0, dp(c, 6), 0, 0);
        l.addView(b);
        android.widget.ScrollView sv = new android.widget.ScrollView(c);
        sv.addView(l);
        return dialog(c).setView(sv).setPositiveButton("OK", null).show();
    }

    /** Меню-список с мелким шрифтом; пункты выбираются стрелками, центром и мышью. */
    public static void menu(Context c, String title, final String[] items, android.content.DialogInterface.OnClickListener l) {
        android.widget.ArrayAdapter<String> a = new android.widget.ArrayAdapter<String>(c, 0, items) {
            @Override
            public View getView(int i, View v, android.view.ViewGroup parent) {
                TextView t = text(getContext(), items[i], 13, TEXT);
                t.setPadding(dp(getContext(), 14), dp(getContext(), 8), dp(getContext(), 14), dp(getContext(), 8));
                return t;
            }
        };
        TextView h = bold(text(c, title, 14, ACCENT));
        h.setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 4));
        dialog(c).setCustomTitle(h).setAdapter(a, l).show();
    }

    public static void toast(Context c, CharSequence s) {
        android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show();
    }
}
