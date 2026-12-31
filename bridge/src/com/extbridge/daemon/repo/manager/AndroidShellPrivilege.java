package com.extbridge.daemon.repo.manager;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
/** Existing root-to-shell fail-closed transition; never run in host tests. */
public final class AndroidShellPrivilege {
    private AndroidShellPrivilege(){}
    public static void dropRootFailClosed() {
        int initUid = android.os.Process.myUid();
        int osUid = -1;
        try { osUid = android.system.Os.getuid(); } catch (Throwable ignored) {}
        if (initUid != 0 && osUid != 0) return;
        try {
            try {
                Class<?> lcCls = Class.forName("libcore.io.Libcore");
                Object osObj = lcCls.getField("os").get(null);
                if (osObj != null) {
                    for (Method m : osObj.getClass().getMethods()) {
                        if ("setgroups".equals(m.getName()) && m.getParameterCount() == 1
                                && m.getParameterTypes()[0] == int[].class) {
                            m.invoke(osObj, (Object) new int[]{2000});
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) {}
            android.system.Os.setgid(2000);
            android.system.Os.setuid(2000);
            int curUid = android.system.Os.getuid();
            int curEuid = android.system.Os.geteuid();
            int curGid = android.system.Os.getgid();
            int curEgid = android.system.Os.getegid();
            if (android.os.Process.myUid() != 2000 || curUid != 2000 || curEuid != 2000
                    || curGid != 2000 || curEgid != 2000) {
                System.err.println("EXTBRIDGE_FATAL_DROP_ROOT_INCOMPLETE uid=" + curUid + " gid=" + curGid);
                System.exit(1);
                return;
            }
            // Best-effort SELinux dynamic transition to u:r:shell:s0 if launched without runcon
            try (FileOutputStream attrOut = new FileOutputStream("/proc/thread-self/attr/current")) {
                attrOut.write("u:r:shell:s0\0".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            } catch (Throwable ignored) {}
            System.out.println("EXTBRIDGE_ROOT_DROPPED_TO_SHELL uid=2000 gid=2000");
        } catch (Throwable t) {
            System.err.println("EXTBRIDGE_FATAL_DROP_ROOT_FAILED: " + t);
            System.exit(1);
        }
    }
}
