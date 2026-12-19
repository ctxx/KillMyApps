package dedeadend.killmyapps.util;

import java.util.List;

public class SuUtils {

    // Root access check is cached: spawning "su" twice per kill was the slowest part.
    private static final long SU_CACHE_MS = 5 * 60 * 1000L;
    private static volatile long suOkUntil = 0;

    public static boolean checkSU() {
        if (System.currentTimeMillis() < suOkUntil)
            return true;
        boolean ok = runScript("exit 0");
        suOkUntil = ok ? System.currentTimeMillis() + SU_CACHE_MS : 0;
        return ok;
    }

    private static boolean runScript(String script) {
        try {
            Process process = Runtime.getRuntime().exec("su");
            return ShellScripts.run(process, script);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            LogHelper.create(LogHelper.TAG_SU, e.getMessage());
            return false;
        }
    }

    private static boolean runAndTrack(String script) {
        boolean ok = runScript(script);
        if (!ok)
            suOkUntil = 0; // force a real re-check next time
        return ok;
    }

    public static boolean killApp(String pkgName, int level) {
        return runAndTrack(ShellScripts.buildKillScript(java.util.Collections.singletonList(pkgName), level));
    }

    /** @return 0 = ok, 1 = ok and list contained KillMyApps itself, -1 = failed */
    public static int killPackages(List<String> packages, int level) {
        if (!runAndTrack(ShellScripts.buildKillScript(packages, level)))
            return -1;
        return ShellScripts.containsSelf(packages) ? 1 : 0;
    }

    public static boolean sleep() {
        return runAndTrack(ShellScripts.SLEEP_SCRIPT);
    }
}
