package io.github.cq61tech.transios.util;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

public final class RootShell {
    private static final String WATCHDOG_FILE = "/data/user_de/0/com.android.systemui/cache/transios_watchdog.dat";

    private RootShell() {}

    public static boolean checkRootAccess() {
        Process process = null;
        try {
            process = Runtime.getRuntime().exec("su");
            try (DataOutputStream os = new DataOutputStream(process.getOutputStream())) {
                os.writeBytes("id\n");
                os.writeBytes("exit\n");
                os.flush();
            }
            boolean finished = process.waitFor(8, TimeUnit.SECONDS);
            if (!finished || process.exitValue() != 0) {
                return false;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.contains("uid=0")) {
                        return true;
                    }
                }
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    public static boolean isWatchdogPausedOnDisk() {
        return runAsRoot("grep -q '^PAUSED:' " + WATCHDOG_FILE);
    }

    public static boolean restartSystemUI() {
        return runAsRoot(
                "rm -f " + WATCHDOG_FILE + "; "
                        + "killall com.android.systemui 2>/dev/null || pkill -f com.android.systemui 2>/dev/null || kill -9 $(pidof com.android.systemui)"
        );
    }

    public static boolean runAsRoot(String command) {
        Process process = null;
        try {
            process = Runtime.getRuntime().exec("su");
            try (DataOutputStream os = new DataOutputStream(process.getOutputStream())) {
                os.writeBytes(command + "\n");
                os.writeBytes("exit\n");
                os.flush();
            }
            return process.waitFor(8, TimeUnit.SECONDS) && process.exitValue() == 0;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }
}
