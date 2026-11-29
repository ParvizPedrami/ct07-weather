package ru.ct07.weather;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.ConnectivityManager;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

/** Скриншоты «Погоды»: настоящий код рисуется Robolectric. Экран CT07: 240×320, 120 dpi, строка состояния 18 px. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 26, qualifiers = "ru-rRU-w320dp-h403dp-port-ldpi", shadows = RuLocaleData.class)
public class WeatherShots {
    @Before public void setUp() throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Moscow"));
        Context c = RuntimeEnvironment.getApplication();
        Prefs.p(c).edit().clear().commit();
        Prefs.setCity(c, "Москва", "", 55.7558, 37.6173);
        Prefs.p(c).edit().putString(Prefs.DATA, LogicTest.fixture())
                .putLong(Prefs.FETCHED, System.currentTimeMillis() - 25 * 60000L).commit();
        Sched.schedule(c);
    }

    static <T extends Activity> T start(Class<T> k) {
        T a = Robolectric.buildActivity(k).setup().get();
        idle();
        return a;
    }

    static void idle() {
        for (int i = 0; i < 4; i++) {
            ShadowLooper.idleMainLooper();
            try { Thread.sleep(50); } catch (InterruptedException ignored) { }
        }
    }

    static void save(Activity a, String name) throws Exception {
        Snap.save(Snap.render(a, Ui.BG, true), name);
    }

    static void saveDialog(Activity a, String name) throws Exception {
        idle();
        Bitmap base = Snap.render(a, Ui.BG, true);
        Dialog d = ShadowDialog.getLatestDialog();
        Canvas cv = new Canvas(base);
        cv.drawColor(0x99000000);
        View v = d.getWindow().getDecorView();
        int w = Snap.W - 16;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(Snap.H - 16, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, w, v.getMeasuredHeight());
        cv.save();
        cv.translate(8, (Snap.H - v.getMeasuredHeight()) / 2f);
        v.draw(cv);
        cv.restore();
        Snap.save(base, name);
    }

    @Test public void s01_main() throws Exception {
        save(start(MainActivity.class), "weather-01-main");
    }

    @Test public void s02_days() throws Exception {
        MainActivity a = start(MainActivity.class);
        View day = a.list.getChildAt(a.list.getChildCount() - 3);
        day.requestFocus();
        Snap.render(a, Ui.BG, true);
        a.scroll.scrollTo(0, 10000);
        save(a, "weather-02-days");
    }

    @Test public void s03_day_details() throws Exception {
        MainActivity a = start(MainActivity.class);
        a.dayDetails(Forecast.load(a), 3);
        saveDialog(a, "weather-03-day");
    }

    @Test public void s04_hours() throws Exception {
        MainActivity a = start(MainActivity.class);
        a.hoursDetails(Forecast.load(a));
        saveDialog(a, "weather-04-hours");
    }

    @Test public void s05_menu() throws Exception {
        MainActivity a = start(MainActivity.class);
        a.onOptions();
        saveDialog(a, "weather-05-menu");
    }

    @Test public void s06_city() throws Exception {
        CityActivity a = start(CityActivity.class);
        a.q.setText("Новгород");
        List<Api.Place> r = new ArrayList<Api.Place>();
        String[][] p = {{"Нижний Новгород", "Нижегородская область"}, {"Великий Новгород", "Новгородская область"},
                {"Новгородка", "Псковская область"}, {"Новгород-Северский", "Черниговская область, Украина"}};
        double[][] ll = {{56.3287, 44.002}, {58.5213, 31.271}, {57.03, 28.92}, {51.98, 33.26}};
        for (int i = 0; i < p.length; i++) {
            Api.Place x = new Api.Place();
            x.name = p[i][0]; x.region = p[i][1]; x.lat = ll[i][0]; x.lon = ll[i][1];
            r.add(x);
        }
        a.show(r, null);
        idle();
        Snap.render(a, Ui.BG, true);
        a.scroll.scrollTo(0, a.list.getChildAt(a.listStart - 1).getTop() - 40);
        save(a, "weather-06-city");
    }

    @Test public void s07_settings() throws Exception {
        save(start(SettingsActivity.class), "weather-07-settings");
    }

    @Test public void s08_update() throws Exception {
        ConnectivityManager cm = (ConnectivityManager) RuntimeEnvironment.getApplication().getSystemService(Context.CONNECTIVITY_SERVICE);
        Shadows.shadowOf(cm).setActiveNetworkInfo(null); // без настоящей сети: релиз подставляем сами
        UpdateActivity a = start(UpdateActivity.class);
        Updater.Release r = new Updater.Release();
        r.tag = "v0.2.0"; r.version = "0.2.0"; r.size = 63 * 1024;
        r.url = "https://github.com/ParvizPedrami/ct07-weather/releases/download/v0.2.0/CT07Weather-0.2.0.apk";
        r.notes = "• Строка погоды в CT07 Home\n• Прогноз осадков по часам\n• Исправлено время восхода для Владивостока";
        a.rel = r;
        a.state.setText("Есть новая версия 0.2.0 (у вас " + Updater.current(a) + ")");
        a.fill();
        idle();
        save(a, "weather-08-update");
    }

    /** Главный экран лаунчера с виджетом (обои и место под иконки нарисованы условно). */
    @Test public void s09_widget() throws Exception {
        Context c = Ui.wrap(RuntimeEnvironment.getApplication());
        Bitmap b = Bitmap.createBitmap(Snap.W, Snap.H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint bg = new Paint();
        bg.setShader(new LinearGradient(0, 0, 0, Snap.H, 0xFF10262B, 0xFF050505, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, Snap.W, Snap.H, bg);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setColor(0xFFFFFFFF);
        t.setTextSize(40);
        t.setTextAlign(Paint.Align.CENTER);
        cv.drawText("22:47", Snap.W / 2f, 124, t);
        t.setTextSize(12);
        t.setColor(0xFFBDBDBD);
        cv.drawText("воскресенье, 29 ноября", Snap.W / 2f, 144, t);
        drawWidget(c, cv, 6, 8, Snap.W - 12, 62);
        Prefs.p(c).edit().clear().commit();
        drawWidget(c, cv, 6, 196, Snap.W - 12, 56);
        t.setTextSize(10);
        t.setColor(0xFF8A8A8A);
        cv.drawText("так виджет выглядит до выбора города", Snap.W / 2f, 266, t);
        Snap.save(b, "weather-09-widget");
    }

    static void drawWidget(Context c, Canvas cv, int x, int y, int w, int h) {
        RemoteViews rv = Widget.views(c);
        FrameLayout host = new FrameLayout(c);
        View v = rv.apply(c, host);
        host.addView(v, new FrameLayout.LayoutParams(w, h));
        host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        host.layout(0, 0, w, h);
        cv.save();
        cv.translate(x, y);
        host.draw(cv);
        cv.restore();
    }
}
