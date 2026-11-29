package ru.ct07.weather;

import android.content.Context;
import android.content.SharedPreferences;

/** Настройки и последний прогноз (JSON Open-Meteo как есть). */
public final class Prefs {
    private Prefs() {}

    public static final String CITY = "city", REGION = "region", LAT = "lat", LON = "lon";
    public static final String DATA = "data", FETCHED = "fetched", ERROR = "error", ATTEMPT = "attempt";
    /** 2 — два раза в сутки, 1 — раз в сутки (утром), 0 — только вручную. */
    public static final String TIMES = "times";
    public static final String UPD_AUTO = "upd_auto", UPD_CHECKED = "upd_checked", UPD_SEEN = "upd_seen";

    public static SharedPreferences p(Context c) {
        return c.getApplicationContext().getSharedPreferences("weather", Context.MODE_PRIVATE);
    }

    public static boolean hasCity(Context c) { return p(c).contains(LAT); }
    public static String city(Context c) { return p(c).getString(CITY, ""); }
    public static double lat(Context c) { return Double.longBitsToDouble(p(c).getLong(LAT, 0)); }
    public static double lon(Context c) { return Double.longBitsToDouble(p(c).getLong(LON, 0)); }
    public static int times(Context c) { return p(c).getInt(TIMES, 2); }
    public static boolean updAuto(Context c) { return p(c).getBoolean(UPD_AUTO, true); }

    public static void setCity(Context c, String name, String region, double lat, double lon) {
        p(c).edit().putString(CITY, name).putString(REGION, region)
                .putLong(LAT, Double.doubleToRawLongBits(lat)).putLong(LON, Double.doubleToRawLongBits(lon))
                .remove(DATA).remove(FETCHED).remove(ERROR).apply();
    }
}
