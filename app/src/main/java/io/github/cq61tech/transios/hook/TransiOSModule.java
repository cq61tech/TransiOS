package io.github.cq61tech.transios.hook;

import android.app.Application;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;

import java.lang.reflect.Method;

import io.github.cq61tech.transios.data.TransiOSPrefs;
import io.github.libxposed.api.XposedModule;

public class TransiOSModule extends XposedModule {
    private static final String TAG = "TransiOS";
    private static final String SYSTEM_UI_PKG = "com.android.systemui";

    @Override
    public void onPackageReady(@NonNull PackageReadyParam param) {
        if (!SYSTEM_UI_PKG.equals(param.getPackageName()) || !param.isFirstPackage()) {
            return;
        }

        SharedPreferences remotePrefs;
        try {
            remotePrefs = getRemotePreferences(TransiOSPrefs.PREFS_NAME);
        } catch (Throwable t) {
            log(Log.ERROR, TAG, "Unable to open RemotePreferences: " + t.getMessage());
            return;
        }

        boolean safeToRun = WatchdogManager.checkAndRecordStart(remotePrefs);
        if (!safeToRun) {
            log(Log.WARN, TAG, "Watchdog triggered (5 consecutive SystemUI restarts). Skipping all hooks.");
            hookSafeModeNotification(param.getClassLoader());
            return;
        }

        if (!remotePrefs.getBoolean(TransiOSPrefs.KEY_MASTER_ENABLED, true)) {
            log(Log.INFO, TAG, "Master switch is OFF. Skipping hooks.");
            return;
        }

        log(Log.INFO, TAG, "Initializing TransiOS hooks in SystemUI");
        StatusBarHook.install(this, param.getClassLoader(), remotePrefs);
        DynamicIslandHook.install(this, param.getClassLoader(), remotePrefs);
        LiquidGlassNotifHook.install(this, param.getClassLoader(), remotePrefs);
    }

    private void hookSafeModeNotification(ClassLoader classLoader) {
        try {
            Method onCreate = Application.class.getDeclaredMethod("onCreate");
            hook(onCreate).intercept(chain -> {
                Object res = chain.proceed();
                Object self = chain.getThisObject();
                if (self instanceof Application app) {
                    WatchdogManager.notifyAppSafeMode(app);
                }
                return res;
            });
        } catch (Throwable ignored) {}
    }
}
