package dev.dotwidget;

import android.content.pm.PackageManager;
import android.os.IBinder;
import android.telephony.SubscriptionManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuBinderWrapper;
import rikka.shizuku.SystemServiceHelper;

/** Everything that needs shell (uid 2000) privileges goes through here. */
final class ShizukuShell {
    private ShizukuShell() {}

    /** TelephonyManager.ALLOWED_NETWORK_TYPES_REASON_USER — the same slot Settings > Preferred network type writes. */
    private static final int REASON_USER = 0;

    static boolean running() {
        try { return Shizuku.pingBinder(); } catch (Throwable t) { return false; }
    }

    static boolean ready() {
        return running() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
    }

    /** Runs a shell command as the shell user and returns stdout+stderr. */
    static String exec(String cmd) throws Exception {
        // newProcess is private in Shizuku API 13 but still works; fine for a personal tool.
        Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
        m.setAccessible(true);
        Process p = (Process) m.invoke(null, new String[]{"sh", "-c", cmd + " 2>&1"}, null, null);
        StringBuilder out = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = r.readLine()) != null) out.append(line).append('\n');
        }
        p.waitFor();
        return out.toString().trim();
    }

    // ---- Telephony (5G / 4G) -------------------------------------------------------------

    private static Object telephony() throws Exception {
        IBinder raw = SystemServiceHelper.getSystemService("phone");
        IBinder wrapped = new ShizukuBinderWrapper(raw);   // calls now arrive with shell's permissions
        Class<?> stub = Class.forName("com.android.internal.telephony.ITelephony$Stub");
        return stub.getMethod("asInterface", IBinder.class).invoke(null, wrapped);
    }

    private static Class<?> iTelephony() throws ClassNotFoundException {
        return Class.forName("com.android.internal.telephony.ITelephony");
    }

    static int dataSubId() {
        return SubscriptionManager.getDefaultDataSubscriptionId();
    }

    static long getAllowedNetworkTypes() throws Exception {
        Method get = iTelephony().getMethod("getAllowedNetworkTypesForReason", int.class, int.class);
        return (long) get.invoke(telephony(), dataSubId(), REASON_USER);
    }

    /**
     * Uses `cmd phone` instead of ITelephony: the AIDL setter's signature changed in Android 17,
     * while the shell command is a stable interface. It takes the mask as a binary string.
     */
    static void setAllowedNetworkTypes(long mask) throws Exception {
        int slot = SubscriptionManager.getSlotIndex(dataSubId());
        String slotArg = slot >= 0 ? "-s " + slot + " " : "";
        String out = exec("cmd phone set-allowed-network-types-for-users " + slotArg + Long.toBinaryString(mask));
        if (out.toLowerCase().contains("error") || out.toLowerCase().contains("exception"))
            throw new IllegalStateException(out);
    }
}
