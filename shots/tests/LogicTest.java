package ru.ct07.weather;

import static org.junit.Assert.*;

import android.content.Context;
import java.io.File;
import java.nio.file.Files;
import java.util.Calendar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Проверки логики без сети: разбор ответа, расписание, сравнение версий, разбор релиза GitHub. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 26)
public class LogicTest {
    static String fixture() throws Exception {
        return new String(Files.readAllBytes(new File(System.getProperty("shots.fixture")).toPath()), "UTF-8");
    }

    @Test public void parseForecast() throws Exception {
        Forecast f = Forecast.parse(fixture());
        assertEquals(24, f.hours.length);
        assertEquals(7, f.days.length);
        assertEquals(10800, f.offset);
        assertEquals(71, f.now.code);
        assertEquals(745, Math.round(f.now.pressureMm));
        assertEquals("ЮЗ", Wmo.wind(f.now.windDir));
        assertEquals("08:39", f.hhmm(f.days[0].sunrise));
    }

    @Test public void temps() {
        assertEquals("0°", Wmo.temp(-0.4));
        assertEquals("−3°", Wmo.temp(-2.6));
        assertEquals("+2°", Wmo.temp(1.5));
        assertEquals("Небольшой снег", Wmo.text(71));
        assertEquals(R.drawable.w_moon, Wmo.icon(0, false));
    }

    @Test public void schedule() {
        Calendar c = Calendar.getInstance();
        c.set(2026, Calendar.NOVEMBER, 29, 12, 0, 0);
        Calendar n = Calendar.getInstance();
        n.setTimeInMillis(Sched.next(2, c.getTimeInMillis()));
        assertEquals(18, n.get(Calendar.HOUR_OF_DAY));
        assertEquals(30, n.get(Calendar.MINUTE));
        n.setTimeInMillis(Sched.next(1, c.getTimeInMillis()));
        assertEquals(30, n.get(Calendar.DAY_OF_MONTH));
        assertEquals(6, n.get(Calendar.HOUR_OF_DAY));
        c.set(Calendar.HOUR_OF_DAY, 20);
        n.setTimeInMillis(Sched.next(2, c.getTimeInMillis()));
        assertEquals(30, n.get(Calendar.DAY_OF_MONTH));
        assertEquals(6, n.get(Calendar.HOUR_OF_DAY));
    }

    @Test public void versions() {
        assertEquals(1, Updater.compare("0.10.0", "0.9.1"));
        assertEquals(0, Updater.compare("0.1", "0.1.0"));
        assertEquals(-1, Updater.compare("0.1.0", "0.1.1"));
        assertEquals(1, Updater.compare("1.0.0-beta", "0.9"));
    }

    @Test public void release() throws Exception {
        String j = "{\"tag_name\":\"v0.2.0\",\"body\":\"Что нового\",\"published_at\":\"2026-12-01T10:00:00Z\",\"assets\":["
                + "{\"name\":\"notes.txt\",\"browser_download_url\":\"https://github.com/x/y/notes.txt\",\"size\":10},"
                + "{\"name\":\"CT07Weather-0.2.0.apk\",\"browser_download_url\":\"https://github.com/ParvizPedrami/ct07-weather/releases/download/v0.2.0/CT07Weather-0.2.0.apk\",\"size\":64000,\"digest\":\"sha256:ABCDEF\"}]}";
        Updater.Release r = Updater.parse(j);
        assertEquals("0.2.0", r.version);
        assertTrue(r.url.endsWith(".apk"));
        assertEquals("abcdef", r.sha256);
        assertEquals(64000, r.size);
        try {
            Updater.parse("{\"tag_name\":\"v1\",\"assets\":[{\"name\":\"a.apk\",\"browser_download_url\":\"http://evil/a.apk\"}]}");
            fail();
        } catch (java.io.IOException expected) { }
    }

    @Test public void providerAndWidget() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        Prefs.setCity(c, "Москва", "", 55.7558, 37.6173);
        Prefs.p(c).edit().putString(Prefs.DATA, fixture()).putLong(Prefs.FETCHED, System.currentTimeMillis()).commit();
        WeatherProvider p = new WeatherProvider();
        p.attachInfo(c, null);
        android.database.Cursor cur = p.query(WeatherProvider.CURRENT, null, null, null, null);
        assertTrue(cur.moveToFirst());
        assertEquals("Москва", cur.getString(0));
        assertTrue(cur.getString(cur.getColumnIndex("line")).contains("снег"));
        assertNotNull(Widget.views(c));
        assertFalse(Sched.stale(c));
    }
}
