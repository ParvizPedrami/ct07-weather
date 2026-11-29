package ru.ct07.weather;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import org.robolectric.shadows.ShadowLooper;

public final class Snap {
    public static final int W = 240, H = 302;

    public static Bitmap render(Activity a, int bg, boolean fullHeight) {
        for (int i = 0; i < 6; i++) {
            ShadowLooper.idleMainLooper();
            try { Thread.sleep(80); } catch (InterruptedException ignored) {}
        }
        ShadowLooper.idleMainLooper();
        View v = a.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, fullHeight ? View.MeasureSpec.EXACTLY : View.MeasureSpec.AT_MOST));
        v.layout(0, 0, W, v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(bg);
        v.draw(c);
        return b;
    }

    public static void save(Bitmap b, String name) throws Exception {
        File dir = new File(System.getProperty("shots.out"));
        dir.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(dir, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
        System.out.println("saved " + name);
    }
}
