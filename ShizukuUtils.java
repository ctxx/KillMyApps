package dedeadend.killmyapps.util;

import android.content.pm.PackageManager;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import rikka.shizuku.Shizuku;

public class ShizukuUtils {

    private static final long TIMEOUT_SECONDS = 10;
    private static final int SHIZUKU_REQ_CODE = 1001;

    public static boolean checkShizuku() {
        try {
            if (!Shizuku.pingBinder())
                return false;

            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED)
                return true;

            CountDownLatch permissionLatch = new CountDownLatch(1);
            AtomicInteger grantResult = new AtomicInteger(PackageManager.PERMISSION_DENIED);

            Shizuku.OnRequestPermissionResultListener listener = (requestCode, result) -> {
                if (requestCode == SHIZUKU_REQ_CODE) {
                    grantResult.set(result);
                    permissionLatch.countDown();
                }
            };

            Shizuku.addRequestPermissionResultListener(listener);
            try {
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED)
                    return true;

                Shizuku.requestPermission(SHIZUKU_REQ_CODE);
                if (!permissionLatch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS))
                    return false;

                return grantResult.get() == PackageManager.PERMISSION_GRANTED
                        && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
            } finally {
                Shizuku.removeRequestPermissionResultListener(listener);
            }
        } catch (Exception e) {
            LogHelper.create(LogHelper.TAG_SHIZUKU, e.getMessage());
            return false;
        }
    }

    private static boolean runScript(String script) {
        try {
            Process process = Shizuku.newProcess(new String[]{"sh"}, null, null);
            return ShellScripts.run(process, script);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            LogHelper.create(LogHelper.TAG_SHIZUKU, e.getMessage());
            return false;
        }
    }

    public static boolean killApp(String pkgName, int level) {
        return runScript(ShellScripts.buildKillScript(java.util.Collections.singletonList(pkgName), level));
    }

    /** @return 0 = ok, 1 = ok and list contained KillMyApps itself, -1 = failed */
    public static int killPackages(List<String> packages, int level) {
        if (!runScript(ShellScripts.buildKillScript(packages, level)))
            return -1;
        return ShellScripts.containsSelf(packages) ? 1 : 0;
    }

    public static boolean sleep() {
        return runScript(ShellScripts.SLEEP_SCRIPT);
    }
}
