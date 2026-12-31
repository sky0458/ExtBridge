package com.extbridge.daemon.repo.manager;
import java.io.*;
/** Original bounded subprocess execution adapter; call sites keep their existing arguments. */
public final class ShellCommandRunner {
    private ShellCommandRunner(){}
    public static String run(String... cmd) {
        final StringBuilder sb = new StringBuilder();
        Process p = null;
        try {
            p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            try { p.getOutputStream().close(); } catch (Throwable ignored) {}
            final java.io.InputStream in = p.getInputStream();
            Thread reader = new Thread(() -> {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(in))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        synchronized (sb) {
                            if (sb.length() < 262144) {
                                sb.append(line).append('\n');
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }, "ExtCmdReader");
            reader.setDaemon(true);
            reader.start();

            boolean finished = p.waitFor(3000L, java.util.concurrent.TimeUnit.MILLISECONDS);
            if (!finished) {
                try { p.destroyForcibly(); } catch (Throwable ignored) {}
                try { in.close(); } catch (Throwable ignored) {}
            }
            reader.join(250L);
        } catch (Throwable ignored) {
        } finally {
            if (p != null) {
                try { p.destroyForcibly(); } catch (Throwable ignored) {}
            }
        }
        synchronized (sb) {
            return sb.toString();
        }
    }
}
