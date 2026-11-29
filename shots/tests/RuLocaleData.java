package ru.ct07.weather;

import java.lang.reflect.Field;
import java.text.DateFormatSymbols;
import java.util.Locale;
import libcore.icu.LocaleData;
import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadows.ShadowLocaleData;

/** Robolectric всегда отдаёт английские названия дней и месяцев; на телефоне с русским языком они русские. */
@Implements(value = LocaleData.class, isInAndroidSdk = false)
public class RuLocaleData extends ShadowLocaleData {
    @Implementation
    public static LocaleData get(Locale locale) {
        LocaleData d = ShadowLocaleData.get(locale);
        DateFormatSymbols ru = DateFormatSymbols.getInstance(new Locale("ru", "RU"));
        String[] longM = java.util.Arrays.copyOf(ru.getMonths(), 12);
        String[] shortM = java.util.Arrays.copyOf(ru.getShortMonths(), 12);
        String[] sa = new String[12];
        for (int i = 0; i < 12; i++)
            sa[i] = new java.text.SimpleDateFormat("LLLL", new Locale("ru")).format(new java.util.GregorianCalendar(2020, i, 1).getTime());
        set(d, "longMonthNames", longM);
        set(d, "shortMonthNames", shortM);
        set(d, "longStandAloneMonthNames", sa);
        set(d, "shortStandAloneMonthNames", shortM);
        set(d, "longWeekdayNames", ru.getWeekdays());
        set(d, "shortWeekdayNames", ru.getShortWeekdays());
        set(d, "longStandAloneWeekdayNames", ru.getWeekdays());
        set(d, "shortStandAloneWeekdayNames", ru.getShortWeekdays());
        return d;
    }

    private static void set(Object o, String f, Object v) {
        try { Field x = o.getClass().getField(f); x.set(o, v); } catch (Throwable ignored) {}
    }
}
