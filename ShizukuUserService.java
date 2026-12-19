package dedeadend.killmyapps.service;

import java.util.Collections;
import java.util.List;

import dedeadend.killmyapps.IKillAppService;
import dedeadend.killmyapps.util.LogHelper;
import dedeadend.killmyapps.util.ShellScripts;

public class ShizukuUserService extends IKillAppService.Stub {

    private static boolean runScript(String script) {
        try {
            Process process = Runtime.getRuntime().exec(new String[]{"sh"});
            return ShellScripts.run(process, script);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            LogHelper.create(LogHelper.TAG_SHIZUKU_PLUS, e.getMessage());
            return false;
        }
    }

    @Override
    public boolean killApp(String pkgName, int level) {
        return runScript(ShellScripts.buildKillScript(Collections.singletonList(pkgName), level));
    }

    @Override
    public int killListOfApps(List<String> packages, int level) {
        if (packages == null || packages.isEmpty())
            return 0;
        if (!runScript(ShellScripts.buildKillScript(packages, level)))
            return -1;
        return ShellScripts.containsSelf(packages) ? 1 : 0;
    }

    @Override
    public void destroy() {
        System.exit(0);
    }

    public boolean sleep() {
        return runScript(ShellScripts.SLEEP_SCRIPT);
    }
}
