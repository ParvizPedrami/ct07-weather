package ru.ct07.weather;

import android.content.Context;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Open-Meteo: прогноз и поиск города. Без ключа, без регистрации. */
public final class Api {
    private Api() {}

    static final String FORECAST = "https://api.open-meteo.com/v1/forecast";
    static final String GEO = "https://geocoding-api.open-meteo.com/v1/search";

    /** Один запрос ~3–5 КБ (сжатый): сейчас, 24 часа и 7 дней. */
    public static String forecastUrl(double lat, double lon) {
        return String.format(Locale.US, "%s?latitude=%.4f&longitude=%.4f"
                + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,is_day,"
                + "wind_speed_10m,wind_direction_10m,wind_gusts_10m,surface_pressure,precipitation"
                + "&hourly=temperature_2m,weather_code,precipitation_probability,is_day&forecast_hours=24"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,"
                + "precipitation_sum,wind_speed_10m_max,sunrise,sunset"
                + "&forecast_days=7&wind_speed_unit=ms&timezone=auto", FORECAST, lat, lon);
    }

    /** Скачивает и сохраняет прогноз. Бросает исключение, сохранив текст ошибки. */
    public static void fetch(Context c) throws IOException {
        if (!Prefs.hasCity(c)) throw new IOException("город не выбран");
        Prefs.p(c).edit().putLong(Prefs.ATTEMPT, System.currentTimeMillis()).apply();
        try {
            String body = Net.getWeather(forecastUrl(Prefs.lat(c), Prefs.lon(c)));
            Forecast.parse(body); // проверка, что ответ целый
            Prefs.p(c).edit().putString(Prefs.DATA, body).putLong(Prefs.FETCHED, System.currentTimeMillis())
                    .remove(Prefs.ERROR).apply();
        } catch (IOException e) {
            Prefs.p(c).edit().putString(Prefs.ERROR, e.getMessage()).apply();
            throw e;
        } catch (JSONException e) {
            Prefs.p(c).edit().putString(Prefs.ERROR, "неверный ответ сервера").apply();
            throw new IOException("неверный ответ сервера");
        }
    }

    public static final class Place {
        public String name, region;
        public double lat, lon;

        public String label() { return region == null || region.isEmpty() ? name : name + ", " + region; }
    }

    public static List<Place> search(String q) throws IOException {
        String url;
        try {
            url = GEO + "?count=10&language=ru&format=json&name=" + URLEncoder.encode(q.trim(), "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) { throw new IOException(e); }
        List<Place> out = new ArrayList<Place>();
        try {
            JSONObject o = new JSONObject(Net.getWeather(url));
            JSONArray a = o.optJSONArray("results");
            if (a == null) return out;
            for (int i = 0; i < a.length(); i++) {
                JSONObject r = a.getJSONObject(i);
                Place p = new Place();
                p.name = r.optString("name");
                String adm = r.optString("admin1", "");
                String country = r.optString("country", "");
                p.region = adm.isEmpty() ? country : (country.isEmpty() || "Россия".equals(country) ? adm : adm + ", " + country);
                p.lat = r.getDouble("latitude");
                p.lon = r.getDouble("longitude");
                out.add(p);
            }
        } catch (JSONException e) {
            throw new IOException("неверный ответ сервера");
        }
        return out;
    }

    /** Крупные города — выбрать без набора текста. */
    public static final Object[][] CITIES = {
            {"Москва", 55.7558, 37.6173}, {"Санкт-Петербург", 59.9386, 30.3141},
            {"Новосибирск", 55.0302, 82.9204}, {"Екатеринбург", 56.8519, 60.6122},
            {"Казань", 55.7887, 49.1221}, {"Нижний Новгород", 56.3287, 44.002},
            {"Челябинск", 55.1544, 61.4297}, {"Самара", 53.2001, 50.15},
            {"Уфа", 54.7431, 55.9678}, {"Ростов-на-Дону", 47.2313, 39.7233},
            {"Краснодар", 45.0448, 38.976}, {"Омск", 54.9924, 73.3686},
            {"Красноярск", 56.0184, 92.8672}, {"Воронеж", 51.672, 39.1843},
            {"Пермь", 58.0105, 56.2502}, {"Волгоград", 48.7194, 44.5018},
            {"Владивосток", 43.1056, 131.874}, {"Минск", 53.9, 27.5667},
    };
}
