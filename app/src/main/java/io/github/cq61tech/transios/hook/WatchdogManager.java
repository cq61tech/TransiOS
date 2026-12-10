package io.github.cq61tech.transios.hook;

import android.app.Application;
import android.content.Intent;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;

import io.github.cq61tech.transios.data.TransiOSPrefs;

public final class WatchdogManager {
    private static final int MAX_CRASHES = 5;
    private static final long WINDOW_MS = 60_000L;
    private static final String STATE_PATH = "/data/user_de/0/com.android.systemui/cache/transios_watchdog.dat";
    private static final String PAUSED_PREFIX = "PAUSED:";

    private WatchdogManager() {}

    public static boolean checkAndRecordStart(SharedPreferences remotePrefs) {
        long resetToken = 0L;
        if (remotePrefs != null) {
            try {
                resetToken = remotePrefs.getLong(TransiOSPrefs.KEY_WATCHDOG_RESET_TOKEN, 0L);
            } catch (Throwable ignored) {}
        }

        File file = new File(STATE_PATH);
        long now = System.currentTimeMillis();
        List<Long> recentStarts = new ArrayList<>();
        long pausedAtToken = -1L;

        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.startsWith(PAUSED_PREFIX)) {
                        pausedAtToken = Long.parseLong(line.substring(PAUSED_PREFIX.length()));
                    } else if (!line.isEmpty()) {
                        long ts = Long.parseLong(line);
                        if (now - ts <= WINDOW_MS && ts <= now) {
                            recentStarts.add(ts);
                        }
                    }
                }
            } catch (Throwable ignored) {}
        }

        if (pausedAtToken >= 0L) {
            if (resetToken > pausedAtToken) {
                recentStarts.clear();
                pausedAtToken = -1L;
            } else {
                return false;
            }
        }

        recentStarts.add(now);
        boolean tripped = recentStarts.size() >= MAX_CRASHES;

        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            try (FileWriter writer = new FileWriter(file, false)) {
                if (tripped) {
                    writer.write(PAUSED_PREFIX + resetToken + "\n");
                } else {
                    for (Long ts : recentStarts) {
                        writer.write(ts + "\n");
                    }
                }
            }
        } catch (Throwable ignored) {}

        return !tripped;
    }

    public static void notifyAppSafeMode(Application systemUiApp) {
        if (systemUiApp == null) return;
        try {
            Intent intent = new Intent(TransiOSPrefs.ACTION_WATCHDOG_TRIPPED);
            intent.setPackage("io.github.cq61tech.transios");
            intent.addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            systemUiApp.sendBroadcast(intent);
        } catch (Throwable ignored) {}
    }
}
