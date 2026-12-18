package dev.dotwidget;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import rikka.shizuku.Shizuku;

/** One-time setup screen: Shizuku permission + permanent WRITE_SECURE_SETTINGS grant. */
public class MainActivity extends Activity {
    private TextView status;
    private final Shizuku.OnRequestPermissionResultListener onResult = (code, res) -> refresh();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(56, 140, 56, 56);
        root.setBackgroundColor(0xFF000000);

        TextView title = text("DEV·WIDGET", 28);
        status = text("", 15);
        status.setPadding(0, 40, 0, 40);

        Button shizuku = button("1. Allow Shizuku access", v -> {
            if (!ShizukuShell.running()) { status.setText("Shizuku is not running.\nOpen the Shizuku app and start it via Wireless debugging."); return; }
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) Shizuku.requestPermission(1);
            refresh();
        });
        Button grant = button("2. Grant debug-toggle permission", v -> {
            if (Toggles.canWriteSecure(this)) { refresh(); status.append("\n\nAlready granted. Nothing to do."); return; }
            if (!ShizukuShell.ready()) { refresh(); status.append("\n\nNeeds Shizuku running + allowed (step 1), or use the adb command below."); return; }
            new Thread(() -> {
            String out;
            try { out = Toggles.grantSecureSettings(this); }
            catch (Throwable t) { Throwable r = t.getCause() != null ? t.getCause() : t; out = r.getClass().getSimpleName() + ": " + r.getMessage(); }
            String o = out;
            runOnUiThread(() -> { refresh(); if (!o.isEmpty()) status.append("\n\n" + o); });
            }).start();
        });

        TextView hint = text("Without Shizuku you can do step 2 from a PC:\nadb shell pm grant " + getPackageName()
                + " android.permission.WRITE_SECURE_SETTINGS", 12);
        hint.setTextColor(0xFF8A8A8A);
        hint.setPadding(0, 48, 0, 0);

        root.addView(title); root.addView(status); root.addView(shizuku); root.addView(grant); root.addView(hint);
        setContentView(root);
        Shizuku.addRequestPermissionResultListener(onResult);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }
    @Override protected void onDestroy() { Shizuku.removeRequestPermissionResultListener(onResult); super.onDestroy(); }

    private void refresh() {
        boolean run = ShizukuShell.running(), ok = ShizukuShell.ready(), sec = Toggles.canWriteSecure(this);
        status.setText((run ? "●" : "○") + " Shizuku running\n"
                + (ok ? "●" : "○") + " Shizuku access allowed  (5G/4G tile)\n"
                + (sec ? "●" : "○") + " Secure settings granted  (USB / WiFi tiles)\n\n"
                + (ok && sec ? "All set. Long-press home screen → Widgets → Dev Widget." : ""));
        DevWidget.render(this);
    }

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(0xFFFFFFFF); t.setTypeface(Typeface.MONOSPACE);
        return t;
    }

    private Button button(String s, android.view.View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(s); b.setAllCaps(false); b.setTypeface(Typeface.MONOSPACE); b.setGravity(Gravity.CENTER);
        b.setOnClickListener(l);
        return b;
    }
}
