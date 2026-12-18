package dev.dotwidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.widget.RemoteViews;
import android.widget.Toast;

public class DevWidget extends AppWidgetProvider {
    static final String A_NET = "dev.dotwidget.NET", A_USB = "dev.dotwidget.USB", A_WIFI = "dev.dotwidget.WIFI";
    private static final String PREFS = "w", K_5G = "is5g", TAG = "DotWidget";

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        PendingResult pr = goAsync();
        new Thread(() -> {
            try {
                if (ShizukuShell.ready()) cache5g(c, NetworkModes.is5gAllowed(ShizukuShell.getAllowedNetworkTypes()));
            } catch (Throwable ignored) {}
            render(c);
            pr.finish();
        }).start();
    }

    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (!A_NET.equals(a) && !A_USB.equals(a) && !A_WIFI.equals(a)) { super.onReceive(c, i); return; }

        // No Shizuku → fall back to Settings' Mobile network page so the tile still does something useful.
        if (A_NET.equals(a) && !ShizukuShell.ready()) {
            Toast.makeText(c, "Shizuku off: pick 5G/4G in Preferred network type", Toast.LENGTH_SHORT).show();
            c.startActivity(new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        PendingResult pr = goAsync();
        new Thread(() -> {
            String err = null;
            try {
                if (A_NET.equals(a)) cache5g(c, Toggles.toggle5g());
                else Toggles.flip(c, A_USB.equals(a) ? Toggles.ADB : Toggles.ADB_WIFI);
            } catch (Throwable t) {
                Log.e(TAG, "toggle " + a + " failed", t);
                Throwable root = t.getCause() != null ? t.getCause() : t;
                err = root.getClass().getSimpleName() + ": " + root.getMessage();
            }
            render(c);
            if (err != null) {
                String msg = err;
                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(c, msg, Toast.LENGTH_LONG).show());
            }
            pr.finish();
        }).start();
    }

    // ---- drawing ----------------------------------------------------------------------------

    static void render(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, DevWidget.class));
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_dev);

        v.setImageViewBitmap(R.id.title, Glyphs.text(c, "DEV TOGGLES", Glyphs.dot(), 14, 0.08f));
        v.setColorStateList(R.id.title, "setImageTintList", R.color.fg_off);
        // Header dot: red = Shizuku live (5G switches in one tap), ring = fallback mode
        v.setImageViewResource(R.id.status, ShizukuShell.ready() ? R.drawable.led_on : R.drawable.led_off);

        SharedPreferences p = c.getSharedPreferences(PREFS, 0);
        boolean is5g = p.getBoolean(K_5G, true);
        boolean usb = Toggles.get(c, Toggles.ADB), wifi = Toggles.get(c, Toggles.ADB_WIFI);

        tile(c, v, R.id.net_tile, R.id.net_led, R.id.net_label, R.id.net_state, is5g, is5g ? "5G" : "4G", "NETWORK");
        tile(c, v, R.id.usb_tile, R.id.usb_led, R.id.usb_label, R.id.usb_state, usb, "USB", usb ? "DEBUG ON" : "DEBUG OFF");
        tile(c, v, R.id.wifi_tile, R.id.wifi_led, R.id.wifi_label, R.id.wifi_state, wifi, "WIFI", wifi ? "ADB ON" : "ADB OFF");

        v.setOnClickPendingIntent(R.id.net_tile, click(c, A_NET, 1));
        v.setOnClickPendingIntent(R.id.usb_tile, click(c, A_USB, 2));
        v.setOnClickPendingIntent(R.id.wifi_tile, click(c, A_WIFI, 3));
        m.updateAppWidget(ids, v);
    }

    private static void tile(Context c, RemoteViews v, int tile, int led, int label, int state,
                             boolean on, String l, String s) {
        v.setInt(tile, "setBackgroundResource", on ? R.drawable.tile_on : R.drawable.tile_off);
        v.setImageViewResource(led, on ? R.drawable.led_on : R.drawable.led_off);
        v.setImageViewBitmap(label, Glyphs.text(c, l, Glyphs.dot(), 30, 0.04f));
        v.setImageViewBitmap(state, Glyphs.text(c, s, Glyphs.mono(), 10, 0.06f));
        v.setColorStateList(label, "setImageTintList", on ? R.color.fg_on : R.color.fg_off);
        v.setColorStateList(state, "setImageTintList", on ? R.color.sub_on : R.color.sub_off);
    }

    private static PendingIntent click(Context c, String action, int req) {
        Intent i = new Intent(c, DevWidget.class).setAction(action);
        return PendingIntent.getBroadcast(c, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static void cache5g(Context c, boolean is5g) {
        c.getSharedPreferences(PREFS, 0).edit().putBoolean(K_5G, is5g).apply();
    }
}
