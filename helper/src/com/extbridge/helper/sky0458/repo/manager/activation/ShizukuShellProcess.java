package com.extbridge.helper.sky0458.repo.manager.activation;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import java.io.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuService;
import rikka.shizuku.Shizuku;
import com.extbridge.helper.sky0458.model.ActivationCommandResult;
/** Real Shizuku remote process IO/FD ownership; no UI or approval prompting. */
public final class ShizukuShellProcess {
    private static final String TAG="ExtBridgeShizuku";
    private ShizukuShellProcess(){}
    public static ActivationCommandResult execShell(long timeoutMs, byte[] stdinBytes, String shellCmd) {
        IRemoteProcess proc = null;
        ParcelFileDescriptor pfdIn = null;
        ParcelFileDescriptor pfdOut = null;
        ParcelFileDescriptor pfdErr = null;
        try {
            IBinder binder = Shizuku.getBinder();
            if (binder == null || !binder.pingBinder()) {
                return new ActivationCommandResult(-1, "Shizuku 服务未运行或连接已断开");
            }
            if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED)
                return new ActivationCommandResult(-1,"尚未授予 ExtBridge 使用 Shizuku 的权限");
            IShizukuService service = IShizukuService.Stub.asInterface(binder);
            if (service == null) {
                return new ActivationCommandResult(-1, "无法获取 Shizuku IShizukuService 接口");
            }
            proc = service.newProcess(
                    new String[]{"/system/bin/sh", "-c", shellCmd},
                    null,
                    "/data/local/tmp"
            );
            if (proc == null) {
                return new ActivationCommandResult(-1, "Shizuku 创建远程 Shell 进程失败");
            }

            pfdIn = proc.getOutputStream();
            pfdOut = proc.getInputStream();
            pfdErr = proc.getErrorStream();

            if (pfdIn != null) {
                if (stdinBytes != null && stdinBytes.length > 0) {
                    final ParcelFileDescriptor stdinRef = pfdIn;
                    pfdIn = null; // Ownership transferred to AutoCloseOutputStream
                    Thread writer = new Thread(() -> {
                        try (OutputStream os = new ParcelFileDescriptor.AutoCloseOutputStream(stdinRef)) {
                            int off = 0;
                            while (off < stdinBytes.length) {
                                int chunk = Math.min(8192, stdinBytes.length - off);
                                os.write(stdinBytes, off, chunk);
                                off += chunk;
                            }
                            os.flush();
                        } catch (Throwable ignored) {}
                    }, "ExtShizukuIn");
                    writer.setDaemon(true);
                    writer.start();
                } else {
                    try { pfdIn.close(); } catch (Throwable ignored) {}
                    pfdIn = null;
                }
            }

            final StringBuilder outBuf = new StringBuilder();
            final StringBuilder errBuf = new StringBuilder();

            Thread outReader = null;
            if (pfdOut != null) {
                final ParcelFileDescriptor outRef = pfdOut;
                outReader = new Thread(() -> {
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(new ParcelFileDescriptor.AutoCloseInputStream(outRef)))) {
                        String ln;
                        while ((ln = br.readLine()) != null) {
                            if (outBuf.length() < 8192) {
                                if (outBuf.length() > 0) outBuf.append('\n');
                                outBuf.append(ln);
                            }
                        }
                    } catch (Throwable ignored) {}
                }, "ExtShizukuOut");
                outReader.setDaemon(true);
                outReader.start();
            }

            Thread errReader = null;
            if (pfdErr != null) {
                final ParcelFileDescriptor errRef = pfdErr;
                errReader = new Thread(() -> {
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(new ParcelFileDescriptor.AutoCloseInputStream(errRef)))) {
                        String ln;
                        while ((ln = br.readLine()) != null) {
                            if (errBuf.length() < 4096) {
                                if (errBuf.length() > 0) errBuf.append('\n');
                                errBuf.append(ln);
                            }
                        }
                    } catch (Throwable ignored) {}
                }, "ExtShizukuErr");
                errReader.setDaemon(true);
                errReader.start();
            }

            final IRemoteProcess procRef = proc;
            final AtomicInteger exitHolder = new AtomicInteger(-1);
            final CountDownLatch latch = new CountDownLatch(1);
            Thread waiter = new Thread(() -> {
                try {
                    exitHolder.set(procRef.waitFor());
                } catch (Throwable ignored) {
                } finally {
                    latch.countDown();
                }
            }, "ExtShizukuWait");
            waiter.setDaemon(true);
            waiter.start();

            boolean finished = latch.await(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                try { proc.destroy(); } catch (Throwable ignored) {}
                closeQuietly(pfdOut);
                closeQuietly(pfdErr);
                if (outReader != null) outReader.join(300);
                if (errReader != null) errReader.join(300);
                return new ActivationCommandResult(-1, "Shizuku Shell 执行超时 (" + timeoutMs + "ms)\n" + mergeOutErr(outBuf, errBuf));
            }

            // Wait briefly for stdout/stderr pipes to flush after sh exits, then force-close FDs in case any background child inherited them
            if (outReader != null) outReader.join(700);
            if (errReader != null) errReader.join(700);
            closeQuietly(pfdOut);
            closeQuietly(pfdErr);

            return new ActivationCommandResult(exitHolder.get(), mergeOutErr(outBuf, errBuf));
        } catch (Throwable t) {
            Log.e(TAG, "execShell failed: "+t.getClass().getSimpleName());
            closeQuietly(pfdIn);
            closeQuietly(pfdOut);
            closeQuietly(pfdErr);
            if (proc != null) {
                try { proc.destroy(); } catch (Throwable ignored) {}
            }
            return new ActivationCommandResult(-1, "Shizuku 执行异常: " + t.getMessage());
        }
    }

    private static String mergeOutErr(StringBuilder out, StringBuilder err) {
        String sOut = out.toString().trim();
        String sErr = err.toString().trim();
        if (sOut.isEmpty()) return sErr;
        if (sErr.isEmpty()) return sOut;
        return sOut + "\n" + sErr;
    }

    private static void closeQuietly(ParcelFileDescriptor pfd) {
        if (pfd != null) {
            try { pfd.close(); } catch (Throwable ignored) {}
        }
    }
}
