package com.extbridge.helper.sky0458.repo.manager.activation;
import android.content.Context;
import com.extbridge.helper.sky0458.model.ActivationCommandResult;
import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Existing isolated app-private ADB server, environment, timeouts and root subprocess adapter. */
public final class NativeAdbProcess {
    private NativeAdbProcess(){}
    public static File getPrivateAdbSocketFile(Context ctx) {
        File sockDir = new File(ctx.getCacheDir(), "asrv");
        if (!sockDir.exists()) {
            sockDir.mkdirs();
        }
        sockDir.setReadable(false, false);
        sockDir.setReadable(true, true);
        sockDir.setWritable(false, false);
        sockDir.setWritable(true, true);
        sockDir.setExecutable(false, false);
        sockDir.setExecutable(true, true);
        return new File(sockDir, "a.sock");
    }

    public static File getAdbFile(Context ctx) {
        return new File(ctx.getApplicationInfo().nativeLibraryDir, "libadb.so");
    }

    public static ActivationCommandResult runSu(long timeoutMs, String shellCmd) {
        Process p = null;
        try {
            p = new ProcessBuilder("su", "-c", shellCmd).redirectErrorStream(true).start();
            try {
                p.getOutputStream().close();
            } catch (Throwable ignored) {}
            final StringBuilder sb = new StringBuilder();
            final Process proc = p;
            Thread reader = new Thread(() -> {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (sb.length() < 8192) {
                            if (sb.length() > 0) sb.append('\n');
                            sb.append(line);
                        }
                    }
                } catch (Throwable ignored) {}
            });
            reader.start();

            boolean finished = p.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                p.destroyForcibly();
                reader.join(500);
                return new ActivationCommandResult(-1, "Root 命令执行超时 (" + timeoutMs + "ms)\n" + sb);
            }
            reader.join(1000);
            return new ActivationCommandResult(p.exitValue(), sb.toString());
        } catch (Throwable t) {
            if (p != null) try { p.destroyForcibly(); } catch (Throwable ignored) {}
            return new ActivationCommandResult(-1, "未找到 su 或无 Root 权限: " + t.getMessage());
        }
    }

    public static ActivationCommandResult runAdb(Context ctx, long timeoutMs, String... args) {
        return runAdbWithStdinFile(ctx, timeoutMs, null, args);
    }

    public static ActivationCommandResult runAdbWithStdinFile(Context ctx, long timeoutMs, File stdinFile, String... args) {
        Process p = null;
        try {
            File adbBin = getAdbFile(ctx);
            File homeDir = new File(ctx.getFilesDir(), "adb_home");
            File dotAndroid = new File(homeDir, ".android");
            File tmpDir = new File(ctx.getCacheDir(), "adb_tmp");
            if (!dotAndroid.exists()) dotAndroid.mkdirs();
            if (!tmpDir.exists()) tmpDir.mkdirs();

            String[] cmd = new String[args.length + 1];
            cmd[0] = adbBin.getAbsolutePath();
            System.arraycopy(args, 0, cmd, 1, args.length);

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(homeDir);
            pb.redirectErrorStream(true);
            File sockFile = getPrivateAdbSocketFile(ctx);
            Map<String, String> env = new HashMap<>(pb.environment());
            env.put("HOME", homeDir.getAbsolutePath());
            env.put("ANDROID_USER_HOME", dotAndroid.getAbsolutePath());
            env.put("ANDROID_SDK_HOME", homeDir.getAbsolutePath());
            env.put("TMPDIR", tmpDir.getAbsolutePath());
            env.remove("ANDROID_ADB_SERVER_PORT");
            env.put("ADB_SERVER_SOCKET", "localfilesystem:" + sockFile.getAbsolutePath());
            env.put("ADB_MDNS", "0");
            env.put("ADB_MDNS_OPENSCREEN", "0");
            pb.environment().clear();
            pb.environment().putAll(env);

            p = pb.start();
            final StringBuilder sb = new StringBuilder();
            final Process proc = p;
            if (stdinFile != null && stdinFile.isFile()) {
                Thread writer = new Thread(() -> {
                    try (InputStream fis = new FileInputStream(stdinFile);
                         OutputStream pos = proc.getOutputStream()) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = fis.read(buf)) > 0) {
                            pos.write(buf, 0, n);
                        }
                        pos.flush();
                    } catch (Throwable ignored) {}
                }, "ExtAdbStdin");
                writer.start();
            } else {
                try {
                    p.getOutputStream().close();
                } catch (Throwable ignored) {}
            }
            Thread reader = new Thread(() -> {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        if (sb.length() < 8192) {
                            if (sb.length() > 0) sb.append('\n');
                            sb.append(line);
                        }
                    }
                } catch (Throwable ignored) {}
            });
            reader.start();

            boolean finished = p.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                p.destroyForcibly();
                reader.join(500);
                return new ActivationCommandResult(-1, "命令执行超时 (" + timeoutMs + "ms)\n" + sb);
            }
            reader.join(1000);
            return new ActivationCommandResult(p.exitValue(), sb.toString());
        } catch (Throwable t) {
            if (p != null) try { p.destroyForcibly(); } catch (Throwable ignored) {}
            return new ActivationCommandResult(-1, "执行出错: " + t.getMessage());
        }
    }

    public static boolean hasSuBinaryHint() {
        String[] paths = {
                "/system/bin/su", "/system/xbin/su", "/sbin/su",
                "/vendor/bin/su", "/debug_ramdisk/su",
                "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su"
        };
        for (String p : paths) {
            try {
                File f = new File(p);
                if (f.exists()) return true;
            } catch (Throwable ignored) {}
        }
        String envPath = System.getenv("PATH");
        if (envPath != null) {
            for (String dir : envPath.split(":")) {
                if (dir == null || dir.isEmpty()) continue;
                try {
                    if (new File(dir, "su").exists()) return true;
                } catch (Throwable ignored) {}
            }
        }
        return false;
    }

}
