package ru.ct07.weather;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.security.MessageDigest;
import java.util.Arrays;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Обновление напрямую с GitHub: последний релиз ParvizPedrami/ct07-weather, файл *.apk из него.
 * Перед установкой проверяется: тот же пакет, версия новее, та же подпись, что у установленного
 * (подделку с чужим ключом Android и так не поставит поверх, но мы и не пытаемся), и SHA-256 из GitHub.
 * Только https. В прошивке (priv-app) ставится без вопросов, иначе Android покажет окно установки.
 */
public final class Updater {
    private Updater() {}

    public static final String REPO = "ParvizPedrami/ct07-weather";
    static final String LATEST = "https://api.github.com/repos/" + REPO + "/releases/latest";
    public static final String PAGE = "https://github.com/" + REPO + "/releases";
    static final long MAX_APK = 8L * 1024 * 1024;

    public static final class Release {
        public String tag, version, notes, url, sha256;
        public long size;
        public String published;
    }

    public interface Progress { void on(long done, long total); }

    public static String current(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (PackageManager.NameNotFoundException e) { return "?"; }
    }

    static int currentCode(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode; }
        catch (PackageManager.NameNotFoundException e) { return 0; }
    }

    /** Последний релиз; null — релизов ещё нет. */
    public static Release latest() throws IOException {
        HttpURLConnection h = Net.open(LATEST, 20000);
        try {
            h.setRequestProperty("Accept", "application/vnd.github+json");
            int code = h.getResponseCode();
            if (code == 404) return null;
            if (code == 403 || code == 429) throw new IOException("GitHub просит подождать, попробуйте через час");
            if (code != 200) throw new IOException("GitHub ответил " + code);
            return parse(Net.read(h.getInputStream(), 256 * 1024));
        } finally {
            h.disconnect();
        }
    }

    static Release parse(String json) throws IOException {
        try {
            JSONObject o = new JSONObject(json);
            Release r = new Release();
            r.tag = o.getString("tag_name");
            r.version = r.tag.startsWith("v") || r.tag.startsWith("V") ? r.tag.substring(1) : r.tag;
            r.notes = o.optString("body", "").trim();
            r.published = o.optString("published_at", "");
            JSONArray a = o.optJSONArray("assets");
            for (int i = 0; a != null && i < a.length(); i++) {
                JSONObject x = a.getJSONObject(i);
                if (x.optString("name").toLowerCase().endsWith(".apk")) {
                    r.url = x.getString("browser_download_url");
                    r.size = x.optLong("size", 0);
                    String d = x.optString("digest", "");
                    if (d.startsWith("sha256:")) r.sha256 = d.substring(7).toLowerCase();
                    break;
                }
            }
            if (r.url == null) throw new IOException("в релизе " + r.tag + " нет APK");
            if (!r.url.startsWith("https://github.com/")) throw new IOException("странная ссылка на APK");
            return r;
        } catch (JSONException e) {
            throw new IOException("неверный ответ GitHub");
        }
    }

    /** 1 — a новее b, 0 — равны, −1 — старее. Сравнение по числам: 0.10.0 > 0.9.1. */
    public static int compare(String a, String b) {
        String[] x = a.split("[^0-9]+"), y = b.split("[^0-9]+");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            long p = i < x.length && !x[i].isEmpty() ? Long.parseLong(x[i]) : 0;
            long q = i < y.length && !y[i].isEmpty() ? Long.parseLong(y[i]) : 0;
            if (p != q) return p > q ? 1 : -1;
        }
        return 0;
    }

    public static boolean newer(Context c, Release r) { return r != null && compare(r.version, current(c)) > 0; }

    /** Куда скачивать: Android 7 отдаёт файл установщику через content://, Android 6 — через file://. */
    public static File apkFile(Context c) {
        File dir = Build.VERSION.SDK_INT >= 24 ? new File(c.getCacheDir(), "upd") : c.getExternalCacheDir();
        if (dir == null) dir = new File(c.getCacheDir(), "upd");
        dir.mkdirs();
        return new File(dir, "update.apk");
    }

    public static File download(Context c, Release r, Progress pr) throws IOException {
        if (r.size > MAX_APK) throw new IOException("файл слишком большой");
        File f = apkFile(c);
        File tmp = new File(f.getPath() + ".part");
        HttpURLConnection h = Net.open(r.url, 30000);
        MessageDigest md;
        try { md = MessageDigest.getInstance("SHA-256"); } catch (Exception e) { throw new IOException(e); }
        try {
            int code = h.getResponseCode();
            if (code != 200) throw new IOException("скачивание: HTTP " + code);
            long total = h.getContentLength() > 0 ? h.getContentLength() : r.size;
            InputStream in = h.getInputStream();
            OutputStream o = new FileOutputStream(tmp);
            try {
                byte[] b = new byte[16384];
                long done = 0;
                int n;
                while ((n = in.read(b)) > 0) {
                    o.write(b, 0, n);
                    md.update(b, 0, n);
                    done += n;
                    if (done > MAX_APK) throw new IOException("файл слишком большой");
                    if (pr != null) pr.on(done, total);
                }
            } finally {
                o.close();
                in.close();
            }
        } finally {
            h.disconnect();
        }
        String sha = hex(md.digest());
        if (r.sha256 != null && !r.sha256.equals(sha)) { tmp.delete(); throw new IOException("контрольная сумма не совпала"); }
        verify(c, tmp);
        if (f.exists()) f.delete();
        if (!tmp.renameTo(f)) throw new IOException("не удалось сохранить файл");
        f.setReadable(true, false);
        return f;
    }

    /** Тот же пакет, версия новее, та же подпись. */
    static void verify(Context c, File apk) throws IOException {
        PackageManager pm = c.getPackageManager();
        PackageInfo n = pm.getPackageArchiveInfo(apk.getPath(), PackageManager.GET_SIGNATURES);
        if (n == null) { apk.delete(); throw new IOException("файл повреждён"); }
        if (!c.getPackageName().equals(n.packageName)) { apk.delete(); throw new IOException("это другое приложение"); }
        if (n.versionCode <= currentCode(c)) { apk.delete(); throw new IOException("версия не новее установленной"); }
        try {
            Signature[] mine = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES).signatures;
            if (n.signatures == null || !Arrays.equals(mine, n.signatures)) {
                apk.delete();
                throw new IOException("подпись не совпадает: файл собран не нашим ключом");
            }
        } catch (PackageManager.NameNotFoundException e) { throw new IOException(e); }
    }

    public static boolean canSilent(Context c) {
        return c.checkSelfPermission(Manifest.permission.INSTALL_PACKAGES) == PackageManager.PERMISSION_GRANTED;
    }

    /** Установка: в прошивке — PackageInstaller без вопросов, иначе — окно установщика Android. */
    public static void install(Context c, File apk) throws IOException {
        if (canSilent(c)) {
            PackageInstaller pi = c.getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            sp.setAppPackageName(c.getPackageName());
            int id = pi.createSession(sp);
            PackageInstaller.Session s = pi.openSession(id);
            try {
                OutputStream o = s.openWrite("base.apk", 0, apk.length());
                InputStream in = new FileInputStream(apk);
                byte[] b = new byte[16384];
                int n;
                while ((n = in.read(b)) > 0) o.write(b, 0, n);
                in.close();
                s.fsync(o);
                o.close();
                Intent done = new Intent(c, InstallReceiver.class);
                s.commit(PendingIntent.getBroadcast(c, id, done, PendingIntent.FLAG_UPDATE_CURRENT).getIntentSender());
            } catch (IOException e) {
                s.abandon();
                throw e;
            } finally {
                s.close();
            }
            return;
        }
        Intent i = new Intent(Intent.ACTION_INSTALL_PACKAGE);
        if (Build.VERSION.SDK_INT >= 24) {
            i.setDataAndType(WeatherProvider.APK, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            i.setDataAndType(Uri.fromFile(apk), "application/vnd.android.package-archive");
        }
        i.putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    /** Раз в неделю вместе с погодой: только проверка и уведомление, без скачивания. */
    static void weeklyCheck(Context c) throws IOException {
        if (!Prefs.updAuto(c)) return;
        long last = Prefs.p(c).getLong(Prefs.UPD_CHECKED, 0);
        if (System.currentTimeMillis() - last < 7 * 86400000L) return;
        Release r = latest();
        Prefs.p(c).edit().putLong(Prefs.UPD_CHECKED, System.currentTimeMillis()).apply();
        if (!newer(c, r) || r.tag.equals(Prefs.p(c).getString(Prefs.UPD_SEEN, ""))) return;
        Prefs.p(c).edit().putString(Prefs.UPD_SEEN, r.tag).apply();
        notify(c, "Доступна «Погода» " + r.version, "Нажмите, чтобы обновить с GitHub");
    }

    static void notify(Context c, String title, String text) {
        PendingIntent pi = PendingIntent.getActivity(c, 1, new Intent(c, UpdateActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c).setSmallIcon(R.drawable.ic_stat).setContentTitle(title)
                .setContentText(text).setContentIntent(pi).setAutoCancel(true).build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(1, n);
    }

    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x & 0xff));
        return s.toString();
    }
}
