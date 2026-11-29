package ru.ct07.weather;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import javax.net.ssl.SSLException;

/** HTTP без библиотек. */
public final class Net {
    private Net() {}

    public static final String UA = "CT07Weather (Android; +https://github.com/ParvizPedrami/ct07-weather)";

    public static boolean online(Context c) {
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo n = cm == null ? null : cm.getActiveNetworkInfo();
        return n != null && n.isConnected();
    }

    public static HttpURLConnection open(String url, int timeoutMs) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(timeoutMs);
        h.setReadTimeout(timeoutMs);
        h.setRequestProperty("User-Agent", UA);
        h.setInstanceFollowRedirects(true);
        return h;
    }

    public static String get(String url, String accept) throws IOException {
        HttpURLConnection h = open(url, 20000);
        try {
            if (accept != null) h.setRequestProperty("Accept", accept);
            int code = h.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            return read(h.getInputStream(), 512 * 1024);
        } finally {
            h.disconnect();
        }
    }

    /**
     * Погода не секретна: если старый Android (заводской 6.0) не доверяет сертификату
     * Let's Encrypt, повторяем тот же запрос по http. Для обновлений приложения так не делаем.
     */
    public static String getWeather(String httpsUrl) throws IOException {
        try {
            return get(httpsUrl, "application/json");
        } catch (SSLException e) {
            return get("http://" + httpsUrl.substring("https://".length()), "application/json");
        }
    }

    static String read(InputStream in, int max) throws IOException {
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                o.write(b, 0, n);
                if (o.size() > max) throw new IOException("слишком большой ответ");
            }
            return o.toString("UTF-8");
        } finally {
            in.close();
        }
    }
}
