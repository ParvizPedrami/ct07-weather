package ru.ct07.weather;

/** Коды погоды WMO (как в Open-Meteo) → текст и значок. */
public final class Wmo {
    private Wmo() {}

    public static String text(int code) {
        switch (code) {
            case 0: return "Ясно";
            case 1: return "Малооблачно";
            case 2: return "Переменная облачность";
            case 3: return "Пасмурно";
            case 45: return "Туман";
            case 48: return "Туман, изморозь";
            case 51: return "Слабая морось";
            case 53: return "Морось";
            case 55: return "Сильная морось";
            case 56: case 57: return "Ледяная морось";
            case 61: return "Небольшой дождь";
            case 63: return "Дождь";
            case 65: return "Ливень";
            case 66: case 67: return "Ледяной дождь";
            case 71: return "Небольшой снег";
            case 73: return "Снег";
            case 75: return "Сильный снег";
            case 77: return "Снежная крупа";
            case 80: return "Кратковременный дождь";
            case 81: return "Ливни";
            case 82: return "Сильные ливни";
            case 85: return "Снегопад";
            case 86: return "Сильный снегопад";
            case 95: return "Гроза";
            case 96: case 99: return "Гроза с градом";
            default: return "—";
        }
    }

    public static int icon(int code, boolean day) {
        if (code == 0) return day ? R.drawable.w_sun : R.drawable.w_moon;
        if (code == 1 || code == 2) return day ? R.drawable.w_partly : R.drawable.w_partly_n;
        if (code == 3) return R.drawable.w_cloud;
        if (code == 45 || code == 48) return R.drawable.w_fog;
        if (code >= 51 && code <= 55) return R.drawable.w_drizzle;
        if (code == 56 || code == 57 || code == 66 || code == 67) return R.drawable.w_sleet;
        if ((code >= 61 && code <= 65) || (code >= 80 && code <= 82)) return R.drawable.w_rain;
        if ((code >= 71 && code <= 77) || code == 85 || code == 86) return R.drawable.w_snow;
        if (code >= 95) return R.drawable.w_storm;
        return R.drawable.w_cloud;
    }

    /** Направление ветра (откуда дует), 8 румбов. */
    public static String wind(int deg) {
        String[] r = {"С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ"};
        return r[((Math.round(deg / 45f) % 8) + 8) % 8];
    }

    public static String temp(double t) {
        long r = Math.round(t);
        if (r == 0) return "0°";
        return (r > 0 ? "+" : "−") + Math.abs(r) + "°";
    }
}
