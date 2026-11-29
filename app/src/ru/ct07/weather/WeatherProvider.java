package ru.ct07.weather;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

/**
 * Только чтение.
 * content://ru.ct07.weather/current — одна строка для лаунчера (температура, текст, значок, город, время).
 * content://ru.ct07.weather/apk/update.apk — скачанное обновление для установщика Android 7.
 */
public class WeatherProvider extends ContentProvider {
    public static final Uri CURRENT = Uri.parse("content://ru.ct07.weather/current");
    public static final Uri APK = Uri.parse("content://ru.ct07.weather/apk/update.apk");
    public static final String ACTION_UPDATED = "ru.ct07.weather.UPDATED";
    static final String[] COLS = {"city", "temp", "text", "code", "is_day", "max", "min", "fetched", "line"};

    @Override public boolean onCreate() { return true; }

    @Override
    public Cursor query(Uri uri, String[] proj, String sel, String[] args, String sort) {
        if (!"/current".equals(uri.getPath())) return null;
        MatrixCursor m = new MatrixCursor(COLS);
        Forecast f = Forecast.load(getContext());
        if (f == null || !Prefs.hasCity(getContext())) return m;
        Forecast.Day d = f.today();
        String temp = Wmo.temp(f.now.temp);
        m.addRow(new Object[]{Prefs.city(getContext()), Math.round(f.now.temp), Wmo.text(f.now.code), f.now.code,
                f.now.day ? 1 : 0, d == null ? null : Math.round(d.max), d == null ? null : Math.round(d.min),
                Prefs.p(getContext()).getLong(Prefs.FETCHED, 0),
                temp + " " + Wmo.text(f.now.code).toLowerCase()});
        m.setNotificationUri(getContext().getContentResolver(), CURRENT);
        return m;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"/apk/update.apk".equals(uri.getPath()) || !"r".equals(mode)) throw new FileNotFoundException();
        File f = Updater.apkFile(getContext());
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return uri.getPath() != null && uri.getPath().startsWith("/apk/") ? "application/vnd.android.package-archive" : null;
    }

    @Override public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
}
