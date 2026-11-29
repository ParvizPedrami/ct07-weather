package ru.ct07.weather;

import android.content.Context;
import java.util.Calendar;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Разобранный ответ Open-Meteo. Время хранится в мс UTC; offset — смещение места прогноза. */
public final class Forecast {
    public static final class Now {
        public double temp, feels, wind, gust, precip, pressureMm;
        public int code, humidity, windDir;
        public boolean day;
        public long time;
        /** false — «сейчас» взято из почасового прогноза (данные старше часа). */
        public boolean measured;
    }

    public static final class Hour {
        public long time;
        public double temp;
        public int code, pop;
        public boolean day;
    }

    public static final class Day {
        public long date;
        public int code, pop;
        public double max, min, rain, wind;
        public long sunrise, sunset;
    }

    public int offset; // секунды
    public String tz;
    public final Now now = new Now();
    public Hour[] hours;
    public Day[] days;

    public static Forecast parse(String json) throws JSONException {
        JSONObject o = new JSONObject(json);
        Forecast f = new Forecast();
        f.offset = o.optInt("utc_offset_seconds", 0);
        f.tz = o.optString("timezone", "");
        JSONObject c = o.getJSONObject("current");
        f.now.time = f.time(c.getString("time"));
        f.now.temp = c.getDouble("temperature_2m");
        f.now.feels = c.optDouble("apparent_temperature", f.now.temp);
        f.now.humidity = c.optInt("relative_humidity_2m", -1);
        f.now.code = c.optInt("weather_code", -1);
        f.now.day = c.optInt("is_day", 1) == 1;
        f.now.wind = c.optDouble("wind_speed_10m", 0);
        f.now.gust = c.optDouble("wind_gusts_10m", 0);
        f.now.windDir = c.optInt("wind_direction_10m", 0);
        f.now.precip = c.optDouble("precipitation", 0);
        double hpa = c.optDouble("surface_pressure", 0);
        f.now.pressureMm = hpa * 0.750062;
        f.now.measured = true;

        JSONObject h = o.getJSONObject("hourly");
        JSONArray ht = h.getJSONArray("time");
        f.hours = new Hour[ht.length()];
        for (int i = 0; i < ht.length(); i++) {
            Hour x = new Hour();
            x.time = f.time(ht.getString(i));
            x.temp = h.getJSONArray("temperature_2m").optDouble(i, 0);
            x.code = h.getJSONArray("weather_code").optInt(i, -1);
            x.pop = h.getJSONArray("precipitation_probability").optInt(i, 0);
            x.day = h.getJSONArray("is_day").optInt(i, 1) == 1;
            f.hours[i] = x;
        }

        JSONObject d = o.getJSONObject("daily");
        JSONArray dt = d.getJSONArray("time");
        f.days = new Day[dt.length()];
        for (int i = 0; i < dt.length(); i++) {
            Day x = new Day();
            x.date = f.time(dt.getString(i) + "T12:00");
            x.code = d.getJSONArray("weather_code").optInt(i, -1);
            x.max = d.getJSONArray("temperature_2m_max").optDouble(i, 0);
            x.min = d.getJSONArray("temperature_2m_min").optDouble(i, 0);
            x.pop = d.getJSONArray("precipitation_probability_max").optInt(i, 0);
            x.rain = d.getJSONArray("precipitation_sum").optDouble(i, 0);
            x.wind = d.getJSONArray("wind_speed_10m_max").optDouble(i, 0);
            x.sunrise = f.time(d.getJSONArray("sunrise").optString(i, dt.getString(i) + "T00:00"));
            x.sunset = f.time(d.getJSONArray("sunset").optString(i, dt.getString(i) + "T00:00"));
            f.days[i] = x;
        }
        return f;
    }

    /** Сохранённый прогноз или null. «Сейчас» подставляется из почасового, если данные устарели. */
    public static Forecast load(Context c) {
        String s = Prefs.p(c).getString(Prefs.DATA, null);
        if (s == null) return null;
        try {
            Forecast f = parse(s);
            f.refreshNow(System.currentTimeMillis());
            return f;
        } catch (JSONException e) {
            return null;
        }
    }

    void refreshNow(long t) {
        if (t - now.time < 90 * 60000L || hours == null) return;
        for (int i = hours.length - 1; i >= 0; i--) {
            if (hours[i].time <= t) {
                if (t - hours[i].time > 3600000L) return; // прогноз кончился — оставляем последнее измерение
                now.temp = hours[i].temp;
                now.feels = hours[i].temp;
                now.code = hours[i].code;
                now.day = hours[i].day;
                now.time = hours[i].time;
                now.measured = false;
                return;
            }
        }
    }

    /** Прогноз на сегодня (по месту прогноза), если есть. */
    public Day today() {
        long t = System.currentTimeMillis();
        for (Day d : days) if (Math.abs(d.date - t) < 12 * 3600000L + 1) return d;
        return days.length > 0 ? days[0] : null;
    }

    /** "2026-11-29T19:00" в часовом поясе места → мс UTC. */
    long time(String s) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(Integer.parseInt(s.substring(0, 4)), Integer.parseInt(s.substring(5, 7)) - 1,
                Integer.parseInt(s.substring(8, 10)),
                Integer.parseInt(s.substring(11, 13)), Integer.parseInt(s.substring(14, 16)));
        return c.getTimeInMillis() - offset * 1000L;
    }

    /** Календарь в часовом поясе места прогноза (а не телефона). */
    public Calendar cal(long t) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.setTimeInMillis(t + offset * 1000L);
        return c;
    }

    public String hhmm(long t) {
        Calendar c = cal(t);
        return String.format(java.util.Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    static final String[] WD = {"", "Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб"};
    static final String[] WDL = {"", "Воскресенье", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота"};
    static final String[] MON = {"янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек"};
    static final String[] MONL = {"января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа",
            "сентября", "октября", "ноября", "декабря"};

    public String dayShort(long t) { return WD[cal(t).get(Calendar.DAY_OF_WEEK)]; }
    public String dayLong(long t) { return WDL[cal(t).get(Calendar.DAY_OF_WEEK)]; }
    public String date(long t) { Calendar c = cal(t); return c.get(Calendar.DAY_OF_MONTH) + " " + MON[c.get(Calendar.MONTH)]; }
    public String dateLong(long t) { Calendar c = cal(t); return c.get(Calendar.DAY_OF_MONTH) + " " + MONL[c.get(Calendar.MONTH)]; }

    /** «Сегодня», «Завтра» или день недели. */
    public String dayName(int i) {
        if (i == 0) return "Сегодня";
        if (i == 1) return "Завтра";
        return dayShort(days[i].date);
    }

    /** «обновлено 07:12» или «обновлено вчера» — по часам телефона. */
    public static String age(long fetched) {
        if (fetched <= 0) return "";
        long d = System.currentTimeMillis() - fetched;
        if (d < 60000L) return "только что";
        if (d < 3600000L) return (d / 60000L) + " мин назад";
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(fetched);
        String hm = String.format(java.util.Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
        Calendar n = Calendar.getInstance();
        if (n.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR) && n.get(Calendar.YEAR) == c.get(Calendar.YEAR)) return "в " + hm;
        n.add(Calendar.DAY_OF_YEAR, -1);
        if (n.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR) && n.get(Calendar.YEAR) == c.get(Calendar.YEAR)) return "вчера в " + hm;
        return c.get(Calendar.DAY_OF_MONTH) + " " + MON[c.get(Calendar.MONTH)] + " в " + hm;
    }
}
