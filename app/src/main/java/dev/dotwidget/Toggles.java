package dev.dotwidget;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;

/** Reads/writes the three toggles. Debugging uses Settings.Global; network uses Shizuku. */
final class Toggles {
    private Toggles() {}

    static final String ADB = Settings.Global.ADB_ENABLED;   // "adb_enabled"
    static final String ADB_WIFI = "adb_wifi_enabled";       // hidden constant Settings.Global.ADB_WIFI_ENABLED

    static boolean get(Context c, String key) {
        return Settings.Global.getInt(c.getContentResolver(), key, 0) == 1;
    }

    static boolean canWriteSecure(Context c) {
        return c.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED;
    }

    /** Flips a Global setting. Prefers our own permission so it works even when Shizuku is dead. */
    static void flip(Context c, String key) throws Exception {
        int next = get(c, key) ? 0 : 1;
        ContentResolver cr = c.getContentResolver();
        if (canWriteSecure(c)) {
            Settings.Global.putInt(cr, key, next);
        } else if (ShizukuShell.ready()) {
            ShizukuShell.exec("settings put global " + key + " " + next);
        } else {
            throw new IllegalStateException("No permission: open Dev Widget app to set up");
        }
    }

    /** One-time: use Shizuku's shell rights to grant ourselves WRITE_SECURE_SETTINGS permanently. */
    static String grantSecureSettings(Context c) throws Exception {
        return ShizukuShell.exec("pm grant " + c.getPackageName() + " " + Manifest.permission.WRITE_SECURE_SETTINGS);
    }

    /** @return true if 5G is now allowed. */
    static boolean toggle5g() throws Exception {
        long cur = ShizukuShell.getAllowedNetworkTypes();
        boolean want5g = !NetworkModes.is5gAllowed(cur);
        ShizukuShell.setAllowedNetworkTypes(NetworkModes.nextMask(cur, want5g));
        return NetworkModes.is5gAllowed(ShizukuShell.getAllowedNetworkTypes());
    }
}
