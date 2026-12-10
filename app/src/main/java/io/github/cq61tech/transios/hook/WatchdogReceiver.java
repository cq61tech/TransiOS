package io.github.cq61tech.transios.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import io.github.cq61tech.transios.TransiOSApp;
import io.github.cq61tech.transios.data.TransiOSPrefs;

public class WatchdogReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !TransiOSPrefs.ACTION_WATCHDOG_TRIPPED.equals(intent.getAction())) {
            return;
        }
        Context deContext = context.createDeviceProtectedStorageContext();
        SharedPreferences local = deContext.getSharedPreferences(
                TransiOSPrefs.LOCAL_STATE_PREFS,
                Context.MODE_PRIVATE
        );
        local.edit().putBoolean(TransiOSPrefs.KEY_WATCHDOG_TRIPPED, true).apply();
        TransiOSApp.notifyWatchdogTrippedFromReceiver();
    }
}
