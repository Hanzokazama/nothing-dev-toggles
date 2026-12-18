package dev.dotwidget;

import android.app.Application;
import org.lsposed.hiddenapibypass.HiddenApiBypass;

public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        // ITelephony is a hidden API; exempt everything so reflection works on Android 14/15.
        HiddenApiBypass.addHiddenApiExemptions("L");
    }
}
