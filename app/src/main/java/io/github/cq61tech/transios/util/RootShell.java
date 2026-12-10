package io.github.cq61tech.transios.util;

import java.io.DataOutputStream;

public final class RootShell {
    private RootShell() {}

    public static boolean restartSystemUI() {
        return runAsRoot("pkill -f com.android.systemui || killall com.android.systemui");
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
            return process.waitFor() == 0;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }
}
