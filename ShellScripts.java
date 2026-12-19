package dedeadend.killmyapps.util;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Shared shell-script builder/runner used by Root, Shizuku and Shizuku+ backends.
 * Kills are run in parallel batches inside ONE shell instead of one process per package.
 */
public final class ShellScripts {

    public static final String SELF_PKG = "dedeadend.killmyapps";

    // Number of concurrent "cmd" processes. Higher = faster but more CPU spike.
    private static final int BATCH_SIZE = 8;
    private static final long TIMEOUT_SECONDS = 30;
    private static final Pattern SAFE_PKG = Pattern.compile("[A-Za-z0-9._]+");

    public static final String SLEEP_SCRIPT = "input keyevent 223";

    private ShellScripts() {
    }

    /** Builds a script that kills every package (except this app) in parallel batches. */
    public static String buildKillScript(Collection<String> packages, int level) {
        StringBuilder sb = new StringBuilder(packages.size() * 64);
        int inBatch = 0;
        for (String pkg : packages) {
            if (pkg == null || SELF_PKG.equals(pkg) || !SAFE_PKG.matcher(pkg).matches())
                continue;
            sb.append('(').append(killCommand(pkg, level)).append(") &\n");
            if (++inBatch == BATCH_SIZE) {
                sb.append("wait\n");
                inBatch = 0;
            }
        }
        return sb.toString();
    }

    /** True if the list contains this app (it must be killed LAST, by the caller). */
    public static boolean containsSelf(Collection<String> packages) {
        return packages.contains(SELF_PKG);
    }

    private static String killCommand(String pkg, int level) {
        switch (level) {
            case 0:
                return "cmd activity kill " + pkg + "; cmd activity set-inactive " + pkg + " true";
            case 2:
                return "cmd activity force-stop " + pkg
                        + "; cmd package suspend " + pkg
                        + " && cmd package unsuspend " + pkg;
            case 1:
            default:
                return "cmd activity force-stop " + pkg;
        }
    }

    /**
     * Feeds the script to an already started shell process and waits for it.
     * Output is redirected to /dev/null inside the shell so pipes can never fill up.
     *
     * @return true if the shell exited with 0
     */
    public static boolean run(Process process, String script) throws IOException, InterruptedException {
        try {
            OutputStream os = process.getOutputStream();
            os.write("exec >/dev/null 2>&1\n".getBytes(StandardCharsets.UTF_8));
            os.write(script.getBytes(StandardCharsets.UTF_8));
            os.write("\nwait\nexit 0\n".getBytes(StandardCharsets.UTF_8));
            os.flush();
            os.close();
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS))
                return false;
            return process.exitValue() == 0;
        } finally {
            process.destroyForcibly();
        }
    }
}
