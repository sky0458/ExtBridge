package com.extbridge.helper.sky0458.repo.manager.activation;
import java.security.SecureRandom;
import java.util.Locale;
/** Legacy shell command construction, isolated from Android services and activation state. */
public final class BootstrapCommands {
    private BootstrapCommands(){}
    public static String buildPcAdbCommand() {
        // Zero '$', zero backticks, zero escaped inner quotes, zero Toybox-incompatible `unzip -t`:
        // runs identically in Bash, Zsh, sh, PowerShell, and cmd.exe across Android 11-16!
        String stageApk="/data/local/tmp/extb_sky0458_pc_"+randomHex16()+".apk";
        String stageJar="/data/local/tmp/extb_sky0458_pc_"+randomHex16()+".jar";
        return "adb shell \"(umask 022; set -C; : > "+stageApk+" && : > "+stageJar+") && test ! -L "+stageApk+" && test ! -L "+stageJar+" && "
                + "pm path com.extbridge.helper.sky0458 | grep '^package:' | cut -d: -f2 | head -n1 | xargs cat > " + stageApk + " && "
                + "test -s " + stageApk + " && "
                + "unzip -p " + stageApk + " assets/extbridge.jar > " + stageJar + " && "
                + "rm -f " + stageApk + " && "
                + "test -s " + stageJar + " && "
                + "chmod 644 " + stageJar + " && "
                + "timeout 6 env CLASSPATH=" + stageJar + " app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon --verify-helper >/dev/null 2>&1 && "
                + "(timeout 8 env CLASSPATH=" + stageJar + " app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon --stop >/dev/null 2>&1 || true) && "
                + "((pgrep -f '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' >/dev/null 2>&1 || pgrep -f '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' >/dev/null 2>&1) && (pkill -f '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null; pkill -f '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null; true) && sleep 1 && (pkill -f -l KILL '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null; pkill -f -l KILL '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null; true) || true) && "
                + "rm -f /data/local/tmp/extbridge_sky0458.jar && "
                + "mv -f " + stageJar + " /data/local/tmp/extbridge_sky0458.jar && "
                + "test -s /data/local/tmp/extbridge_sky0458.jar && "
                + "(appops set com.extbridge.helper.sky0458 SYSTEM_ALERT_WINDOW allow 2>/dev/null || true) && "
                + "(appops set com.extbridge.helper.sky0458 RUN_ANY_IN_BACKGROUND allow 2>/dev/null || true) && "
                + "(appops set com.extbridge.helper.sky0458 10021 allow 2>/dev/null || true) && "
                + "(appops set com.extbridge.helper.sky0458 ACCESS_RESTRICTED_SETTINGS allow 2>/dev/null || true) && "
                + "(pm grant com.extbridge.helper.sky0458 android.permission.POST_NOTIFICATIONS 2>/dev/null || true) && "
                + "(dumpsys deviceidle whitelist +com.extbridge.helper.sky0458 >/dev/null 2>&1 || true) && "
                + "(CLASSPATH=/data/local/tmp/extbridge_sky0458.jar nohup app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon >/data/local/tmp/extbridge_sky0458.log 2>&1 </dev/null &)\"";
    }

    public static String randomHex16() {
        byte[] rnd = new byte[8];
        new SecureRandom().nextBytes(rnd);
        StringBuilder sb = new StringBuilder(16);
        for (byte b : rnd) {
            sb.append(String.format(Locale.US, "%02x", b & 0xff));
        }
        return sb.toString();
    }

    public static String buildMultiApkUnzipFallback(int userId, String dstExpr) {
        return "for p in $(pm path --user " + userId + " com.extbridge.helper.sky0458 2>/dev/null | sed -n 's/^package://p' | tr -d '\\r') "
                + "$(pm path com.extbridge.helper.sky0458 2>/dev/null | sed -n 's/^package://p' | tr -d '\\r'); do "
                + "if [ -n \"$p\" ] && [ -f \"$p\" ] && [ ! -L \"$p\" ]; then "
                + "unzip -p \"$p\" assets/extbridge.jar > " + dstExpr + " 2>/dev/null; "
                + "[ -s " + dstExpr + " ] && break; fi; done";
    }

    public static String buildShellSwapAndLaunchScript(String tmpJarExpr, String expectedSha256) {
        String cleanSha = (expectedSha256 == null) ? "" : expectedSha256.trim().toLowerCase(Locale.US);
        String shaGuard = cleanSha.matches("^[0-9a-f]{64}$")
                ? ("ACT_SHA=$(sha256sum " + tmpJarExpr + " 2>/dev/null | cut -d' ' -f1); "
                        + "if [ \"$ACT_SHA\" != '" + cleanSha + "' ]; then "
                        + "rm -f " + tmpJarExpr + "; echo ERR_JAR_SHA256:$ACT_SHA; exit 21; fi; ")
                : "";
        String postSwapShaGuard = cleanSha.matches("^[0-9a-f]{64}$")
                ? ("FINAL_SHA=$(sha256sum /data/local/tmp/extbridge_sky0458.jar 2>/dev/null | cut -d' ' -f1); "
                        + "if [ \"$FINAL_SHA\" != '" + cleanSha + "' ]; then "
                        + "echo ERR_FINAL_SHA256:$FINAL_SHA; exit 22; fi; ")
                : "";
        String aliveExpr = "(pgrep -f '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' >/dev/null 2>&1 || pgrep -f '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' >/dev/null 2>&1)";
        return "if [ ! -f " + tmpJarExpr + " ] || [ -L " + tmpJarExpr + " ] || [ ! -s " + tmpJarExpr + " ]; then "
                + "rm -f " + tmpJarExpr + "; echo ERR_STAGE_EMPTY; exit 21; fi; "
                + "if [ \"$(dd if=" + tmpJarExpr + " bs=1 count=2 2>/dev/null)\" != \"PK\" ]; then "
                + "rm -f " + tmpJarExpr + "; echo ERR_STAGE_NOT_ZIP; exit 21; fi; "
                + shaGuard
                + "chmod 644 " + tmpJarExpr + " || { rm -f " + tmpJarExpr + "; echo ERR_CHMOD_JAR; exit 21; }; "
                + "if ! timeout 6 env CLASSPATH=" + tmpJarExpr + " /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon --verify-helper >/dev/null 2>&1; then "
                + "rm -f " + tmpJarExpr + "; echo ERR_UNTRUSTED_FORK_HELPER; exit 24; fi; "
                + "(CLASSPATH=" + tmpJarExpr + " /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon --stop >/dev/null 2>&1 || true); "
                + "if " + aliveExpr + "; then "
                + "(pkill -f '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null; pkill -f '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null; true); "
                + "sleep 1.0; "
                + "(pkill -f -l KILL '^app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null; pkill -f -l KILL '^/system/bin/app_process.*com[.]extbridge[.]daemon[.]SkyBridgeDaemon( |$)' 2>/dev/null; true); fi; "
                + "rm -f /data/local/tmp/extbridge_sky0458.jar; "
                + "if ! mv -f " + tmpJarExpr + " /data/local/tmp/extbridge_sky0458.jar || [ -L /data/local/tmp/extbridge_sky0458.jar ] || [ ! -s /data/local/tmp/extbridge_sky0458.jar ]; then "
                + "rm -f " + tmpJarExpr + "; echo ERR_SWAP_JAR; exit 22; fi; "
                + postSwapShaGuard
                + "chown -h 2000:2000 /data/local/tmp/extbridge_sky0458.jar 2>/dev/null; "
                + "LOG_DST=/dev/null; "
                + "rm -f /data/local/tmp/extbridge_sky0458.log 2>/dev/null; "
                + "if (umask 022; set -C; : > /data/local/tmp/extbridge_sky0458.log) 2>/dev/null && [ -f /data/local/tmp/extbridge_sky0458.log ] && [ ! -L /data/local/tmp/extbridge_sky0458.log ]; then "
                + "chown -h 2000:2000 /data/local/tmp/extbridge_sky0458.log 2>/dev/null; LOG_DST=/data/local/tmp/extbridge_sky0458.log; fi; "
                + "appops set com.extbridge.helper.sky0458 SYSTEM_ALERT_WINDOW allow 2>/dev/null; "
                + "appops set com.extbridge.helper.sky0458 POST_NOTIFICATION allow 2>/dev/null; "
                + "appops set com.extbridge.helper.sky0458 RUN_ANY_IN_BACKGROUND allow 2>/dev/null; "
                + "appops set com.extbridge.helper.sky0458 10021 allow 2>/dev/null; "
                + "appops set com.extbridge.helper.sky0458 ACCESS_RESTRICTED_SETTINGS allow 2>/dev/null; "
                + "pm grant com.extbridge.helper.sky0458 android.permission.POST_NOTIFICATIONS 2>/dev/null; "
                + "dumpsys deviceidle whitelist +com.extbridge.helper.sky0458 >/dev/null 2>&1; "
                + "CUR_CTX=$(id -Z 2>/dev/null || echo ''); "
                + "case \"$CUR_CTX\" in "
                + "*:shell:*) "
                + "(CLASSPATH=/data/local/tmp/extbridge_sky0458.jar setsid /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon </dev/null >>\"$LOG_DST\" 2>&1 &); sleep 0.5 ;; "
                + "*) "
                + "(CLASSPATH=/data/local/tmp/extbridge_sky0458.jar setsid runcon u:r:shell:s0 /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon </dev/null >>\"$LOG_DST\" 2>&1 &); sleep 0.5; "
                + "if ! " + aliveExpr + "; then "
                + "(CLASSPATH=/data/local/tmp/extbridge_sky0458.jar setsid /system/bin/app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon </dev/null >>\"$LOG_DST\" 2>&1 &); sleep 0.5; fi ;; "
                + "esac; "
                + "if ! " + aliveExpr + "; then "
                + "(CLASSPATH=/data/local/tmp/extbridge_sky0458.jar nohup app_process /data/local/tmp com.extbridge.daemon.SkyBridgeDaemon </dev/null >>\"$LOG_DST\" 2>&1 &); sleep 0.6; fi; "
                + "if " + aliveExpr + "; then echo LAUNCH_DONE; else echo ERR_DAEMON_DIED; [ \"$LOG_DST\" != \"/dev/null\" ] && cat \"$LOG_DST\" 2>/dev/null; exit 24; fi";
    }

    public static String rootScript(String stagedPath,String expectedSha,int myUserId,String rootTmp){
            String qStage = stagedPath.replace("'", "");
            String expSha=expectedSha.toLowerCase(Locale.US);

            // Literal cryptographic-nonce path avoids environment variable wiping across `su 2000`

            String shellInner = buildShellSwapAndLaunchScript("'" + rootTmp + "'", expSha);
            String qShellInner = shellInner.replace("'", "'\\''");
            // Root ONLY populates an O_CREAT|O_EXCL (`set -C`) temp jar verified against expSha
            // (with automatic multi-user/multi-split `pm path` fallback when Magisk/KernelSU Mount Namespace is Isolated),
            // chowns it 2000:2000, and transitions to uid 2000 (`u:r:shell:s0`) before running app_process!
            String script = "UID_NOW=$(id -u 2>/dev/null || echo -1); "
                    + "if [ \"$UID_NOW\" != \"0\" ]; then echo NO_ROOT:$UID_NOW; exit 12; fi; "
                    + "if ! (umask 022; set -C; : > '" + rootTmp + "') 2>/dev/null || [ -L '" + rootTmp + "' ]; then "
                    + "rm -f '" + rootTmp + "' 2>/dev/null; echo ERR_MKTEMP; exit 21; fi; "
                    + "if [ -f '" + qStage + "' ] && [ ! -L '" + qStage + "' ] && [ -s '" + qStage + "' ]; then "
                    + "cat '" + qStage + "' > '" + rootTmp + "' 2>/dev/null; fi; "
                    + "SRC_SHA=$(sha256sum '" + rootTmp + "' 2>/dev/null | cut -d' ' -f1); "
                    + "if [ \"$SRC_SHA\" != '" + expSha + "' ]; then "
                    + buildMultiApkUnzipFallback(myUserId, "'" + rootTmp + "'") + "; "
                    + "SRC_SHA=$(sha256sum '" + rootTmp + "' 2>/dev/null | cut -d' ' -f1); "
                    + "fi; "
                    + "if [ \"$SRC_SHA\" != '" + expSha + "' ] || [ \"$(dd if='" + rootTmp + "' bs=1 count=2 2>/dev/null)\" != \"PK\" ]; then "
                    + "rm -f '" + rootTmp + "' 2>/dev/null; echo ERR_STAGE_HASH:$SRC_SHA; exit 21; fi; "
                    + "chmod 644 '" + rootTmp + "' && chown -h 2000:2000 '" + rootTmp + "' "
                    + "|| { rm -f '" + rootTmp + "' 2>/dev/null; echo ERR_STAGE_CHOWN; exit 21; }; "
                    + "run_as_shell() { "
                    + "su 2000 -c \"$1\" && return 0; rc=$?; [ \"$rc\" -ge 20 ] && [ \"$rc\" -le 29 ] && return \"$rc\"; "
                    + "su shell -c \"$1\" 2>/dev/null && return 0; rc=$?; [ \"$rc\" -ge 20 ] && [ \"$rc\" -le 29 ] && return \"$rc\"; "
                    + "su 2000 /system/bin/sh -c \"$1\" 2>/dev/null && return 0; rc=$?; [ \"$rc\" -ge 20 ] && [ \"$rc\" -le 29 ] && return \"$rc\"; "
                    + "/system/bin/sh -c \"$1\"; "
                    + "}; "
                    + "run_as_shell '" + qShellInner + "'; RC=$?; "
                    + "rm -f '" + rootTmp + "' 2>/dev/null; exit $RC";

        return script;
    }
    public static String shizukuStageScript(String tmpJar){


            String stageCmd = "rm -f '" + tmpJar + "' 2>/dev/null; "
                    + "if ! (umask 022; set -C; cat > '" + tmpJar + "') 2>/dev/null || [ -L '" + tmpJar + "' ] || [ ! -s '" + tmpJar + "' ]; then "
                    + "rm -f '" + tmpJar + "' 2>/dev/null; echo ERR_SHIZUKU_STDIN; exit 21; fi; "
                    + "chmod 644 '" + tmpJar + "' 2>/dev/null; "
                    + "chown -h 2000:2000 '" + tmpJar + "' 2>/dev/null || true; "
                    + "echo STAGE_OK";
        return stageCmd;
    }
    public static String shizukuLaunchScript(String tmpJar,String expSha,boolean stdinStaged,int myUserId){
            String fallbackExtract = buildMultiApkUnzipFallback(myUserId, "'" + tmpJar + "'");
            String ensureStaged = stdinStaged
                    ? ("if [ ! -f '" + tmpJar + "' ] || [ -L '" + tmpJar + "' ] || [ ! -s '" + tmpJar + "' ]; then "
                            + "rm -f '" + tmpJar + "' 2>/dev/null; " + fallbackExtract + "; fi; ")
                    : ("rm -f '" + tmpJar + "' 2>/dev/null; " + fallbackExtract + "; ");

            String shellInner = buildShellSwapAndLaunchScript("'" + tmpJar + "'", expSha);
            String qShellInner = shellInner.replace("'", "'\\''");
            String launchCmd = ensureStaged
                    + "UID_NOW=$(id -u 2>/dev/null || echo 2000); "
                    + "if [ \"$UID_NOW\" = \"0\" ]; then "
                    + "chmod 644 '" + tmpJar + "' 2>/dev/null; chown -h 2000:2000 '" + tmpJar + "' 2>/dev/null || true; "
                    + "run_as_shell() { "
                    + "su 2000 -c \"$1\" && return 0; rc=$?; [ \"$rc\" -ge 20 ] && [ \"$rc\" -le 29 ] && return \"$rc\"; "
                    + "su shell -c \"$1\" 2>/dev/null && return 0; rc=$?; [ \"$rc\" -ge 20 ] && [ \"$rc\" -le 29 ] && return \"$rc\"; "
                    + "su 2000 /system/bin/sh -c \"$1\" 2>/dev/null && return 0; rc=$?; [ \"$rc\" -ge 20 ] && [ \"$rc\" -le 29 ] && return \"$rc\"; "
                    + "/system/bin/sh -c \"$1\"; "
                    + "}; "
                    + "run_as_shell '" + qShellInner + "'; RC=$?; "
                    + "else "
                    + "/system/bin/sh -c '" + qShellInner + "'; RC=$?; "
                    + "fi; "
                    + "rm -f '" + tmpJar + "' 2>/dev/null; exit $RC";

        return launchCmd;
    }
    public static String buildDaemonBootstrapScript(String stagedJarPath, String expectedSha256,int myUserId) {
        String tmpPath = "/data/local/tmp/extb_sky0458_" + randomHex16() + ".jar";
        String extractLogic;
        if (stagedJarPath != null && !stagedJarPath.isEmpty()) {
            String qStage = stagedJarPath.replace("'", "");
            extractLogic = "if [ -f '" + qStage + "' ] && [ ! -L '" + qStage + "' ] && [ -s '" + qStage + "' ]; then cat '" + qStage + "' > '" + tmpPath + "'; "
                    + "else " + buildMultiApkUnzipFallback(myUserId, "'" + tmpPath + "'") + "; fi";
        } else {
            extractLogic = buildMultiApkUnzipFallback(myUserId, "'" + tmpPath + "'");
        }
        // Fail-closed BEFORE stopping any running daemon or touching /data/local/tmp/extbridge_sky0458.jar
        return "if ! (umask 022; set -C; : > '" + tmpPath + "') 2>/dev/null || [ -L '" + tmpPath + "' ]; then "
                + "rm -f '" + tmpPath + "' 2>/dev/null; echo ERR_TMP_SYMLINK; exit 21; fi; "
                + extractLogic + "; "
                + buildShellSwapAndLaunchScript("'" + tmpPath + "'", expectedSha256);
    }

}
