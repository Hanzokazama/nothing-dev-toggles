package dev.dotwidget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

import java.io.File;

/**
 * Widgets can't use custom fonts in TextViews, so text is drawn into a white bitmap
 * and tinted by the launcher (so light/dark theme colours still apply).
 * Fonts are read from the phone's own /system/fonts — Nothing OS ships them.
 */
final class Glyphs {
    private Glyphs() {}

    private static Typeface dot, mono;

    static Typeface dot()  { return dot  != null ? dot  : (dot  = load("Ndot-57.otf", Typeface.MONOSPACE)); }
    static Typeface mono() { return mono != null ? mono : (mono = load("LetteraMonoLL-Regular.otf", Typeface.MONOSPACE)); }

    private static Typeface load(String name, Typeface fallback) {
        File f = new File("/system/fonts/" + name);
        try { return f.canRead() ? Typeface.createFromFile(f) : fallback; } catch (Throwable t) { return fallback; }
    }

    static Bitmap text(Context c, String s, Typeface tf, float sp, float letterSpacing) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(tf);
        p.setColor(0xFFFFFFFF);
        p.setTextSize(sp * c.getResources().getDisplayMetrics().scaledDensity);
        p.setLetterSpacing(letterSpacing);
        Paint.FontMetrics fm = p.getFontMetrics();
        int w = Math.max(1, (int) Math.ceil(p.measureText(s)));
        int h = Math.max(1, (int) Math.ceil(fm.descent - fm.ascent));
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        new Canvas(b).drawText(s, 0, -fm.ascent, p);
        return b;
    }
}
