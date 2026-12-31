package com.extbridge.daemon;

import com.extbridge.daemon.repo.manager.AndroidSurfaceTransactions;

import android.app.ActivityManager;
import com.extbridge.common.domain.MirrorGeometry;
import com.extbridge.common.domain.DisplaySettings;
import com.extbridge.daemon.domain.SettingsDomain;
import com.extbridge.daemon.service.SettingsService;
import com.extbridge.daemon.app.SettingsGraph;
import com.extbridge.daemon.app.BrightnessGraph;
import com.extbridge.daemon.service.BrightnessService;
import com.extbridge.daemon.model.BrightnessRecord;
import com.extbridge.daemon.domain.BrightnessDomain;
import android.app.ActivityOptions;
import android.app.WallpaperManager;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentProviderClient;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorSpace;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.PointF;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.Drawable;
import android.hardware.HardwareBuffer;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.hardware.input.InputManager;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Display;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyCharacterMap;
import android.content.pm.ProviderInfo;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SkyBridgeDaemon implements Runnable {
    private static final com.extbridge.common.repo.manager.OwnedDisplays OWNED = new com.extbridge.common.repo.manager.OwnedDisplays();
    private static final com.extbridge.common.repo.manager.VirtualDisplayResources VIRTUALS = new com.extbridge.common.repo.manager.VirtualDisplayResources(OWNED);
    private static final com.extbridge.daemon.repo.manager.AndroidProjectionResources OUTPUT_RESOURCES = new com.extbridge.daemon.repo.manager.AndroidProjectionResources(VIRTUALS);
    private static com.extbridge.common.service.DisplaySessionService displaySession;
    private static com.extbridge.daemon.controller.DisplayEvents displayEvents;
    private static com.extbridge.daemon.controller.DisplayWireController displayWire;
    private static volatile com.extbridge.common.model.Screen legacyTarget;
    private static final long DISPLAY_EPOCH = new java.security.SecureRandom().nextLong();
    private static volatile boolean legacySuspended;
    private static volatile long resourceGeneration;
    private static volatile boolean legacyProjectionAccepted;
    private static com.extbridge.common.model.Screen lastLegacyGeometry;

    private static final String EXPECTED_HELPER_CERT_SHA256 = com.extbridge.common.protocol.ForkIdentity.CERT_SHA256;
    private static final String CONF_PATH = "/data/local/tmp/extbridge_sky0458.conf";
    private static final String APP_CONF_PATH = "/data/local/tmp/extbridge_sky0458_apps.conf";
    private static final SettingsService SETTINGS = SettingsGraph.create(CONF_PATH, APP_CONF_PATH);
    private static final int VD_FLAGS_COMPAT = 0x44CB; // includes ROTATES_WITH_CONTENT (0x0080)
    private static final int VD_FLAGS_DEX_FIXED = 0x444B; // strips ROTATES_WITH_CONTENT -> lock landscape desktop!
    private static final Object sDisplayLock = new Object();
    private static final ExecutorService sBinderPushExec = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ExtBinderPush");
        t.setDaemon(true);
        return t;
    });
    private static final ExecutorService sBgIoExec = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ExtBgIo");
        t.setDaemon(true);
        return t;
    });
    private static final ScheduledExecutorService sBgSchedExec = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "ExtBgSched");
        t.setDaemon(true);
        return t;
    });

    private static Context sCtx;
    private static DisplayManager sDm;
    private static InputManager sIm;
    private static Handler sHandler;
    private static IBinder sCtlBinder;


    private static volatile int sExtId = -1;
    private static volatile int sLastPushedExtId = -1;
    private static volatile int sVdId = -1;
    private static volatile String sVdUniqueId;
    private static volatile String sRenderMode = "NONE";

    private static volatile int sCreatedVdW = 0;
    private static volatile int sCreatedVdH = 0;

    private static final int EDGE_MARGIN_MIN_PX = 48;


    private static volatile int sLastInjectStatus = 1; // 1=ok, -1=SecurityException (INJECT_EVENTS denied), -2=other error
    private static volatile boolean sShuttingDown = false;
    private static volatile boolean sCleanupDoneOnShutdown = false;
    private static volatile boolean sForceRebuild = false;
    private static volatile boolean sSideVdAttempted = false;
    private static volatile int sLastSideVdAttemptMode = -1;

    private static final int SPLIT_GAP_PX = 8;
    private static volatile int sMirrorMode = 0;       // 0=DeX独立桌面, 1=原生镜像
    private static volatile int sMirrorSideMode = 1;   // 0=纯黑原生镜像, 1=贴边信息条, 2=宽边栏+系统小组件
    private static volatile int sSideVdId = -1;


    private static volatile MirrorGeometry sMirGeom = new MirrorGeometry(0, 0, 0, 0, 0, 0);


    private static volatile int sD0W = 0;
    private static volatile int sD0H = 0;
    private static volatile int sMirX = 0;
    private static volatile int sMirY = 0;
    private static volatile int sMirW = 0;
    private static volatile int sMirH = 0;
    private static volatile int sLastAppliedMirSideMode = -1;
    private static volatile DisplayManager.DisplayListener sMirrorDisplayListener;
    private static volatile int sFullscreenPolicy = 1; // 1=强制横屏大屏全屏策略, 0=兼容

    private static volatile long sLastHomeCheckMs = 0L;
    private static final String DIM_BACKUP_PATH = "/data/local/tmp/extbridge_sky0458_dim.bak";
    private static final String CTL_SOCKET_NAME=com.extbridge.daemon.repo.manager.AndroidDaemonControlServer.CTL_SOCKET_NAME;

    private static boolean isTrustedDaemonServerUid(int uid) {
        return com.extbridge.common.service.PeerTrustService.systemOrShell(uid);
    }

    public static void main(String[] args) {
        try {
            com.extbridge.daemon.repo.manager.AndroidShellPrivilege.dropRootFailClosed();
            if (args != null && args.length > 0 && "--verify-helper".equals(args[0])) {
                Looper.prepareMainLooper();
                sCtx=com.extbridge.daemon.repo.manager.AndroidDaemonServices.systemContext();
                int vUid = getVerifiedHelperUid();
                System.exit(vUid > 0 ? 0 : 3);
                return;
            }
            if (args != null && args.length > 0 && "--stop".equals(args[0])) {
                CONTROL_SERVER.stopTrusted();
                System.exit(0);
                return;
            }
            if (CONTROL_SERVER.officialDaemonPresent()) {
                System.err.println("EXTBRIDGE_CONFLICT: Stop upstream daemon before starting Sky0458.");
                System.exit(4);
                return;
            }
            if (!CONTROL_SERVER.start()) {
                System.err.println("EXTBRIDGE_LOCK_BUSY another daemon instance still holds @" + CTL_SOCKET_NAME);
                System.exit(2);
                return;
            }
            Looper.prepareMainLooper();
            Context sysCtx=com.extbridge.daemon.repo.manager.AndroidDaemonServices.systemContext();
            try {
                sCtx = sysCtx.createPackageContext("com.android.shell", Context.CONTEXT_IGNORE_SECURITY);
            } catch (Throwable t) {
                System.err.println("createPackageContext failed: " + t);
                sCtx = sysCtx;
            }
            sCtx = fixShellContext(sCtx);
            if (getVerifiedHelperUid() <= 0) {
                System.err.println("EXTBRIDGE_SECURITY_REJECT fork helper is not pinned");
                System.exit(3);
                return;
            }
            sDm = (DisplayManager) sCtx.getSystemService(Context.DISPLAY_SERVICE);
            if(hasUpstreamVirtualDisplay()) {
                System.err.println("EXTBRIDGE_CONFLICT: upstream display name quarantined; stop competing controller");
                System.exit(4);return;
            }
            sIm = (InputManager) sCtx.getSystemService(Context.INPUT_SERVICE);

            ANDROID_SERVICES.connect();ANDROID_SERVICES.initializeReflection();MODE_PLATFORM.initialize();initSurfaceReflection();
            // Always recover stale external input associations and orphan brightness backup on startup
            unbindInput();
            restoreOrphanScreenDimBackup();
            loadConf();

            sCtlBinder=createDaemonBinder();
            sHandler = new Handler(Looper.getMainLooper());
            com.extbridge.daemon.app.DisplayGraph graph=new com.extbridge.daemon.app.DisplayGraph(sDm,OWNED,DISPLAY_EPOCH,
                new com.extbridge.daemon.repo.LegacyOutputRepository(){
                    public int activeId(){return sExtId;}
                    public boolean suspended(){return legacySuspended;}
                    public int[] ownedIds(){return OWNED.ids();}
                    public boolean selectionAllowed(){return !hasUpstreamVirtualDisplay();}
                    public void requestSelectedLegacy(){
                        legacySuspended=false;
                        sHandler.post(()->{try{tick();}catch(Throwable ignored){}});
                    }
                    public void suspendLegacy(){
                        legacySuspended=true;
                        if(sExtId>0||OUTPUT_RESOURCES.getVd()!=null||OUTPUT_RESOURCES.getSideVd()!=null)cleanupDisplay(true);
                        legacyTarget=null;
                        notifyHelperSync();
                    }
                });
            displaySession=graph.session;
            displayWire=graph.wire;
            displayEvents = new com.extbridge.daemon.controller.DisplayEvents(sDm, displaySession,
                id -> {
                    synchronized (sDisplayLock) {
                        OWNED.removed(id);
                        if (legacyTarget != null && legacyTarget.id == id) {
                            legacyTarget = null;
                            cleanupDisplay(false);
                            notifyHelperSync();
                        }
                    }
                }, () -> {
                    if (!sShuttingDown) sHandler.post(() -> {
                        try { tick(); } catch (Throwable t) {
                            System.err.println("EXTBRIDGE_DISPLAY_EVENT_FAILED " + t.getClass().getSimpleName());
                        }
                    });
                });
            try { displayEvents.start(sHandler); }
            catch (RuntimeException denied) { System.err.println("EXTBRIDGE_DISPLAY_LISTENER_UNAVAILABLE"); }
            // Push Binder IMMEDIATELY on dedicated thread (<250ms) BEFORE queuing slow dumpsys/appops jobs!
            enqueuePushBinderToHelper(true);
            for (long retryDelayMs : new long[]{400L, 1100L, 2400L}) {
                sHandler.postDelayed(() -> {
                    if (!sShuttingDown && !PEER.alive()) {
                        enqueuePushBinderToHelper(true);
                    }
                }, retryDelayMs);
            }

            PEER.registerNeedBinder(sysCtx);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                sShuttingDown = true;
                if (displayEvents != null) try { displayEvents.close(); } catch (RuntimeException ignored) {}
                cleanupDisplay(true);
            }));

            System.out.println("EXTBRIDGE_V3_DAEMON_STARTED cfg=" + SkyBridgeDaemon.CONFIG.virtualWidth() + "x" + SkyBridgeDaemon.CONFIG.virtualHeight() + "@" + SkyBridgeDaemon.CONFIG.dpi() + "dpi," + SkyBridgeDaemon.CONFIG.virtualFps() + "fps");
            System.out.flush();

            sBgIoExec.execute(() -> {
                if (getVerifiedHelperUid() > 0) {
                    try { runCmdOut("appops", "set", "com.extbridge.helper.sky0458", "10021", "allow"); } catch (Throwable ignored) {}
                    try { runCmdOut("appops", "set", "com.extbridge.helper.sky0458", "ACCESS_RESTRICTED_SETTINGS", "allow"); } catch (Throwable ignored) {}
                    try { runCmdOut("appops", "set", "com.extbridge.helper.sky0458", "SYSTEM_ALERT_WINDOW", "allow"); } catch (Throwable ignored) {}
                }
                grantAppWidgetBind();
                // Only a selected legacy output may trigger display/task sanitization.
                synchronized(sDisplayLock){if(sExtId>0&&!legacySuspended)sanitizeSystemHomeTasks(true);}
            });
            sHandler.post(new SkyBridgeDaemon());
            Looper.loop();
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void initSurfaceReflection(){AndroidSurfaceTransactions.initSurfaceReflection();}
    private static Object newSurfaceTx() throws Exception{return AndroidSurfaceTransactions.newSurfaceTx();}
    private static void closeSurfaceTx(Object tx){AndroidSurfaceTransactions.closeSurfaceTx(tx);}

    private static float clampFps(float fps, float def) {
        return DisplaySettings.clampFps(fps, def);
    }

    private static boolean isValidPackageName(String pkg) { return com.extbridge.daemon.service.TaskAuthorityService.validPackage(pkg); }

    private static boolean isValidClassName(String cls) { return com.extbridge.daemon.service.TaskAuthorityService.validClass(cls); }

    @Override
    public void run() {
        if (sShuttingDown) return;
        try {
            tick();
        } catch (Throwable t) {
            t.printStackTrace();
        }
        if (!sShuttingDown && sHandler != null) {
            sHandler.postDelayed(this, 1500);
        }
    }

    private static boolean hasUpstreamVirtualDisplay() {
        if(sDm==null)return false;
        try{
            for(Display display:sDm.getDisplays()){
                String name=display.getName();
                if("RedmiKPad-Extended".equals(name)||"RedmiKPad-MirrorSide".equals(name))return true;
            }
        }catch(RuntimeException ignored){}
        return false;
    }

    /** Existing privileged users may only resolve the already-selected display. */
    private static Display findExternalDisplay() {
        com.extbridge.common.model.Screen target = legacyTarget;
        if (target == null || sDm == null || legacySuspended || displaySession==null
                || !displaySession.matches(target.id,target.generation)) return null;
        Display d = sDm.getDisplay(target.id);
        return com.extbridge.common.repo.manager.AndroidScreenRepository.matchesLegacy(d,target) ? d : null;
    }

    private static Display refreshLegacyTarget() {
        if (displaySession == null) return null;
        displaySession.refresh();
        if (legacySuspended) return null;
        com.extbridge.common.model.Screen next = displaySession.legacyTarget();
        com.extbridge.common.model.Screen previous = legacyTarget;
        if (previous != null && (next == null || previous.id != next.id || previous.generation != next.generation)) {
            // Restore only the previous confirmed output; do not rebind a reused ID.
            boolean stillSame = displaySession.matches(previous.id, previous.generation);
            boolean switching = next != null && stillSame;
            if (!switching) legacyTarget = null;
            cleanupDisplay(switching);
            legacyTarget = null;
        }
        legacyTarget = next;
        return findExternalDisplay();
    }

    private static boolean isHelperProcessRunning(){return HELPER_TRANSPORT.isHelperProcessRunning();}

    // Existing platform resources stay behind a narrow mode lifecycle port.
    private static final com.extbridge.daemon.service.LegacyProjectionService legacyProjection =
            com.extbridge.daemon.app.LegacyProjectionGraph.create(new com.extbridge.daemon.repo.LegacyProjectionRepository(){
                public boolean mirrorMode(){return sMirrorMode==1;}
                public boolean desktopPresent(){return OUTPUT_RESOURCES.getVd()!=null;}
                public boolean mirrorPresent(){return OUTPUT_RESOURCES.getMir0Sc()!=null;}
                public boolean sidePresent(){return OUTPUT_RESOURCES.getSideVd()!=null;}
                public boolean rootPresent(){return OUTPUT_RESOURCES.getRootSc()!=null;}
                public boolean stockFallback(){return "NATIVE_MIRROR_STOCK".equals(sRenderMode);}
                public boolean forceRebuild(){return sForceRebuild;}
                public void clearForceRebuild(){sForceRebuild=false;}
                public void clearSideAttempt(){sSideVdAttempted=false;}
                public int sideMode(){return sMirrorSideMode;}
                public boolean sideAttempted(){return sSideVdAttempted;}
                public int lastSideAttemptMode(){return sLastSideVdAttemptMode;}
                public int externalId(){return sExtId;}
                public int sideId(){return sSideVdId;}
                public int lastPushedId(){return sLastPushedExtId;}
                public void markPushedId(int id){sLastPushedExtId=id;}
                public boolean helperBinderAlive(){return PEER.alive();}
                public void cleanup(){cleanupDisplay(false);}
                public void attachMirror(int id){attachMirrorDisplay(id);}
                public void attachDesktop(int id){attachDisplay(id);}
                public boolean updateMirrorGeometry(){return SkyBridgeDaemon.updateMirrorGeometry(true);}
                public boolean reassert(){return SkyBridgeDaemon.reassert();}
                public void failAttach(String reason){failedLegacyAttach(reason);}
                public void rescueSideTasks(int svd){
                    final long lease=resourceGeneration;
                    sBgIoExec.execute(()->{
                        synchronized(sDisplayLock){
                            if(lease==resourceGeneration&&!legacySuspended)rescueStrayTasksOnSideVd(svd);
                        }
                    });
                }
                public void applySurfaceTransform(){SkyBridgeDaemon.applySurfaceTransform();}
                public void notifyHelper(){notifyHelperSync();}
                public void pushBinder(){enqueuePushBinderToHelper(true);}
                public void checkInput(){SkyBridgeDaemon.checkInput();}
                public void enforceRunningTasks(){enforceRunningExtTasksFullscreen(sFullscreenPolicy==1);}
            });

    private static void tick() {
        long nowMs = SystemClock.uptimeMillis();
        if (!PEER.alive()
                && (nowMs - PEER.lastAttempt() >= 2500L)
                && isHelperProcessRunning()) {
            enqueuePushBinderToHelper(false);
        }
        if (sExtId > 0 && !legacySuspended && nowMs - sLastHomeCheckMs >= 3000L) {
            sLastHomeCheckMs = nowMs;
            scheduleHomeSanitize();
        }
        synchronized (sDisplayLock) {
            if (sShuttingDown) return;
            if (!VIRTUALS.retryFailed()) {System.err.println("EXTBRIDGE_RELEASE_PENDING");return;}
            if (!legacySuspended && hasUpstreamVirtualDisplay()) {
                legacySuspended=true;
                displaySession.suspend();
                if(sExtId>0 || OUTPUT_RESOURCES.getVd()!=null || OUTPUT_RESOURCES.getSideVd()!=null)cleanupDisplay(true);
                legacyTarget=null;
                notifyHelperSync();
                return;
            }
            Display ext = refreshLegacyTarget();
            if (ext == null) {
                sLastPushedExtId = -1;
                if (sExtId >= 0 || OUTPUT_RESOURCES.getVd() != null || OUTPUT_RESOURCES.getMir0Sc() != null || OUTPUT_RESOURCES.getSideVd() != null) {
                    System.out.println("EXTBRIDGE_DETACHED");
                    cleanupDisplay(false);
                }
                return;
            }
            int extId = ext.getDisplayId();
            com.extbridge.common.model.Screen geometryBefore = lastLegacyGeometry;
            com.extbridge.common.model.Screen geometryNow = legacyTarget;
            lastLegacyGeometry = geometryNow;
            com.extbridge.daemon.model.PhysicalModeDelta delta=CONFIG.observeCurrent();
            boolean physSizeChanged=delta.size||(geometryBefore!=null&&geometryNow!=null&&!geometryNow.sameGeometry(geometryBefore));
            boolean physFpsChanged=delta.fps;

            legacyProjection.update(extId,physSizeChanged,physFpsChanged);
        }
    }

    private static boolean isValidDims(int w, int h) {
        return DisplaySettings.validDims(w,h);
    }

    private static int normalizeRot(int rot) {
        return DisplaySettings.normalizeRotation(rot);
    }

    private static int computeAutoDpi(int w, int h) {
        return DisplaySettings.autoDpi(w,h);
    }

    private static void attachDisplay(int extId) {
        if(OUTPUT_RESOURCES.getVd()!=null||OUTPUT_RESOURCES.getSideVd()!=null){System.err.println("EXTBRIDGE_RELEASE_PENDING");return;}
        sForceRebuild = false;
        try {
            CONFIG.prepareDesktop();
            System.out.println("EXTBRIDGE_ATTACHING extId=" + extId + " phys=" + SkyBridgeDaemon.CONFIG.physicalWidth() + "x" + SkyBridgeDaemon.CONFIG.physicalHeight() + "@" + SkyBridgeDaemon.CONFIG.physicalFps() + " virt=" + SkyBridgeDaemon.CONFIG.virtualWidth() + "x" + SkyBridgeDaemon.CONFIG.virtualHeight() + "@" + SkyBridgeDaemon.CONFIG.dpi() + " rot=" + (SkyBridgeDaemon.CONFIG.rotation() * 90));
            Class<?> scCls = Class.forName("android.view.SurfaceControl");
            Class<?> bCls = Class.forName("android.view.SurfaceControl$Builder");

            boolean bbqOk=OUTPUT_RESOURCES.prepareDesktopSurface(scCls,bCls,SkyBridgeDaemon.CONFIG.virtualWidth(),SkyBridgeDaemon.CONFIG.virtualHeight(),SkyBridgeDaemon.CONFIG.virtualFps(),mode->sRenderMode=mode);

            int vdFlags=(sFullscreenPolicy==1)?VD_FLAGS_DEX_FIXED:VD_FLAGS_COMPAT;
            OUTPUT_RESOURCES.createDesktopDisplay(sDm,SkyBridgeDaemon.CONFIG.virtualWidth(),SkyBridgeDaemon.CONFIG.virtualHeight(),SkyBridgeDaemon.CONFIG.dpi(),SkyBridgeDaemon.CONFIG.virtualFps(),vdFlags);

            if (OUTPUT_RESOURCES.getVd() == null || OUTPUT_RESOURCES.getVd().getDisplay() == null) {
                System.out.println("EXTBRIDGE_CREATE_VD_FAILED");
                failedLegacyAttach("CREATE_VD_FAILED");
                return;
            }
            Display vdDisp = OUTPUT_RESOURCES.getVd().getDisplay();
            sVdId = vdDisp.getDisplayId();
            sCreatedVdW = SkyBridgeDaemon.CONFIG.virtualWidth();
            sCreatedVdH = SkyBridgeDaemon.CONFIG.virtualHeight();
            try {
                sVdUniqueId = (String) Display.class.getMethod("getUniqueId").invoke(vdDisp);
            } catch (Throwable t) {
                sVdUniqueId = null;
            }

            applyDisplayFullscreenPolicy(sVdId, sFullscreenPolicy == 1);

            if (!bbqOk && SkyBridgeDaemon.ANDROID_SERVICES.mMirrorDisplay() != null) {
                OUTPUT_RESOURCES.setMirrorSc(mirrorDisplaySafe(sVdId));
                if (OUTPUT_RESOURCES.getMirrorSc() != null) {
                    Object tx0 = newSurfaceTx();
                    try {
                        AndroidSurfaceTransactions.reparent(tx0, OUTPUT_RESOURCES.getMirrorSc(), OUTPUT_RESOURCES.getScaleSc());
                        AndroidSurfaceTransactions.apply(tx0);
                    } finally {
                        closeSurfaceTx(tx0);
                    }
                }
            }

            sExtId = extId;
            if(!applySurfaceTransform()||!reassert()){failedLegacyAttach("DESKTOP_REQUEST_REJECTED");return;}
            POINTER.center(SkyBridgeDaemon.CONFIG.virtualWidth()*.5f,SkyBridgeDaemon.CONFIG.virtualHeight()*.5f);
            syncInput();
            launchLauncher();
            scheduleHomeSanitize();
            enqueuePushBinderToHelper(true);
            if (SPLIT.active() && sHandler != null) {
                postForLease(() -> relayoutSplitTasks(false), 220L);
            } else if (sHandler != null) {
                postForLease(SkyBridgeDaemon::ensureLauncherTaskFullscreenInBg, 220L);
            }
            notifyHelperSync();

            System.out.println("EXTBRIDGE_ATTACHED_OK vdId=" + sVdId + " render=" + sRenderMode);
            System.out.flush();
        } catch (Throwable t) {
            failedLegacyAttach("DESKTOP_EXCEPTION_"+t.getClass().getSimpleName());
        }
    }

    private static Object mirrorDisplaySafe(int displayId) {
        if (SkyBridgeDaemon.ANDROID_SERVICES.mMirrorDisplay() == null || SkyBridgeDaemon.ANDROID_SERVICES.wm() == null) return null;
        try {
            Class<?> scCls = Class.forName("android.view.SurfaceControl");
            if (SkyBridgeDaemon.ANDROID_SERVICES.mMirrorDisplay().getParameterCount() == 2) {
                Object outSc = scCls.getConstructor().newInstance();
                Object ok = SkyBridgeDaemon.ANDROID_SERVICES.mMirrorDisplay().invoke(SkyBridgeDaemon.ANDROID_SERVICES.wm(), displayId, outSc);
                return (ok instanceof Boolean && (Boolean) ok) ? outSc : null;
            }
            return SkyBridgeDaemon.ANDROID_SERVICES.mMirrorDisplay().invoke(SkyBridgeDaemon.ANDROID_SERVICES.wm(), displayId);
        } catch (Throwable t) {
            t.printStackTrace();
            return null;
        }
    }

    private static void registerMirrorDisplayListener() {
        if (sDm == null || sHandler == null || sMirrorDisplayListener != null) return;
        sMirrorDisplayListener = new DisplayManager.DisplayListener() {
            @Override public void onDisplayAdded(int displayId) {}
            @Override public void onDisplayRemoved(int displayId) {}
            @Override public void onDisplayChanged(int displayId) {
                if (displayId == 0 && sMirrorMode == 1 && !sShuttingDown && sHandler != null) {
                    Runnable syncGeom = () -> {
                        if (!sShuttingDown && sMirrorMode == 1 && OUTPUT_RESOURCES.getMir0Sc() != null) {
                            updateMirrorGeometry(true);
                        }
                    };
                    sHandler.post(syncGeom);
                    postForLease(syncGeom, 120L);
                }
            }
        };
        try {
            sDm.registerDisplayListener(sMirrorDisplayListener, sHandler);
        } catch (Throwable t) {
            sMirrorDisplayListener = null;
        }
    }

    private static void unregisterMirrorDisplayListener() {
        if (sDm != null && sMirrorDisplayListener != null) {
            try { sDm.unregisterDisplayListener(sMirrorDisplayListener); } catch (Throwable ignored) {}
            sMirrorDisplayListener = null;
        }
    }

    private static void attachMirrorDisplay(int extId) {
        if(OUTPUT_RESOURCES.getVd()!=null||OUTPUT_RESOURCES.getSideVd()!=null){System.err.println("EXTBRIDGE_RELEASE_PENDING");return;}
        sForceRebuild = false;
        try {
            Class<?> scCls = Class.forName("android.view.SurfaceControl");
            Class<?> bCls = Class.forName("android.view.SurfaceControl$Builder");

            Object mir0 = mirrorDisplaySafe(0);
            if (mir0 == null) {
                // Ultimate safety fallback to pure system mirror if mirrorDisplay(0) is unavailable on this ROM
                sExtId = extId;
                sVdId = -1;
                sSideVdId = -1;
                sRenderMode = "NATIVE_MIRROR_STOCK";
                legacyProjectionAccepted=false;
                try {
                    if (SkyBridgeDaemon.ANDROID_SERVICES.wm() != null && SkyBridgeDaemon.ANDROID_SERVICES.mReplaceContent() != null) {
                        SkyBridgeDaemon.ANDROID_SERVICES.mReplaceContent().invoke(SkyBridgeDaemon.ANDROID_SERVICES.wm(), extId, null);
                    }
                } catch (Throwable t) {
                    System.err.println("EXTBRIDGE_REPLACE_CONTENT_NULL_ERR: " + t);
                }
                enqueuePushBinderToHelper(true);
                notifyHelperSync();
                System.out.println("EXTBRIDGE_MIRROR_FALLBACK_STOCK extId=" + extId);
                return;
            }

            OUTPUT_RESOURCES.prepareMirrorLayers(scCls,bCls,mir0);

            boolean sideReady = false;
            if (sMirrorSideMode > 0) {
                sSideVdAttempted = true;
                sLastSideVdAttemptMode = sMirrorSideMode;
                try {
                    OUTPUT_RESOURCES.prepareSideSurface(scCls,bCls,SkyBridgeDaemon.CONFIG.physicalWidth(),SkyBridgeDaemon.CONFIG.physicalHeight());

                    if (OUTPUT_RESOURCES.getSideSurf() != null) {
                        int sideDpi = Math.max(120, Math.min(360, Math.round(Math.min(SkyBridgeDaemon.CONFIG.physicalWidth(), SkyBridgeDaemon.CONFIG.physicalHeight()) * 200f / 1440f)));
                        int chosenFlags=OUTPUT_RESOURCES.createSideDisplay(sDm,SkyBridgeDaemon.CONFIG.physicalWidth(),SkyBridgeDaemon.CONFIG.physicalHeight(),sideDpi,clampFps(SkyBridgeDaemon.CONFIG.physicalFps(),60f));
                        if (OUTPUT_RESOURCES.getSideVd() != null && OUTPUT_RESOURCES.getSideVd().getDisplay() != null) {
                            sSideVdId = OUTPUT_RESOURCES.getSideVd().getDisplay().getDisplayId();
                            applyDisplayFullscreenPolicy(sSideVdId, false);
                            sideReady = true;
                            System.out.println("EXTBRIDGE_SIDE_VD_OK id=" + sSideVdId + " flags=0x" + Integer.toHexString(chosenFlags));
                        }
                    }
                } catch (Throwable t) {
                    t.printStackTrace();
                }
                if (!sideReady) {
                    OUTPUT_RESOURCES.releaseFailedSide(sSideVdId);
                    sSideVdId = -1;
                }
            }

            sExtId = extId;
            sVdId = -1;
            POINTER.centerMirror(SkyBridgeDaemon.CONFIG.physicalWidth()*.5f,SkyBridgeDaemon.CONFIG.physicalHeight()*.5f);
            sRenderMode = sideReady ? "MIRROR_SIDEBAR" : "MIRROR_COMP";
            sLastAppliedMirSideMode = -1;
            initMirrorCursorOverlay(scCls, bCls);
            registerMirrorDisplayListener();
            updateMirrorGeometry(false);
            if(sMirW<=0||sMirH<=0||!reassert()){failedLegacyAttach("MIRROR_REQUEST_REJECTED");return;}
            grantAppWidgetBind();
            startMirrorCursorPoller();
            enqueuePushBinderToHelper(true);
            notifyHelperSync();
            System.out.println("EXTBRIDGE_MIRROR_ATTACHED extId=" + extId + " sideVdId=" + sSideVdId
                    + " d0=" + sD0W + "x" + sD0H + " mir=" + sMirW + "x" + sMirH + "@" + sMirX + "," + sMirY);
            System.out.flush();
        } catch (Throwable t) {
            failedLegacyAttach("MIRROR_EXCEPTION_"+t.getClass().getSimpleName());
        }
    }

    private static boolean updateMirrorGeometry(boolean notifyOnChange) {
        try {
            if (OUTPUT_RESOURCES.getRootSc() == null || OUTPUT_RESOURCES.getBgSc() == null || OUTPUT_RESOURCES.getMir0Sc() == null || OUTPUT_RESOURCES.getMir0WrapSc() == null || sDm == null) return false;
            Point d0Pt = readDisplay0RealSize();
            int curD0W = (d0Pt.x > 0 && d0Pt.y > 0) ? d0Pt.x : 1920;
            int curD0H = (d0Pt.x > 0 && d0Pt.y > 0) ? d0Pt.y : 1200;

            MirrorGeometry next = MirrorGeometry.fit(SkyBridgeDaemon.CONFIG.physicalWidth(),SkyBridgeDaemon.CONFIG.physicalHeight(),curD0W,curD0H,sMirrorSideMode,EDGE_MARGIN_MIN_PX);
            float fit=Math.min(SkyBridgeDaemon.CONFIG.physicalWidth()/(float)curD0W,SkyBridgeDaemon.CONFIG.physicalHeight()/(float)curD0H);
            int mirX=next.mirX, mirY=next.mirY, mirW=next.mirW, mirH=next.mirH;

            boolean changed = (curD0W != sD0W || curD0H != sD0H
                    || mirW != sMirW || mirH != sMirH || mirX != sMirX || mirY != sMirY
                    || sMirrorSideMode != sLastAppliedMirSideMode);
            if (!changed && notifyOnChange) return false;

            sD0W = curD0W;
            sD0H = curD0H;
            sMirW = mirW;
            sMirH = mirH;
            sMirX = mirX;
            sMirY = mirY;
            sMirGeom = next;
            sLastAppliedMirSideMode = sMirrorSideMode;

            int leftW = Math.max(0, mirX);
            int rightW = Math.max(0, SkyBridgeDaemon.CONFIG.physicalWidth() - (mirX + mirW));
            int topH = Math.max(0, mirY);
            int bottomH = Math.max(0, SkyBridgeDaemon.CONFIG.physicalHeight() - (mirY + mirH));
            boolean hasHoriz = (leftW >= EDGE_MARGIN_MIN_PX || rightW >= EDGE_MARGIN_MIN_PX);
            boolean hasVert = !hasHoriz && (topH >= EDGE_MARGIN_MIN_PX || bottomH >= EDGE_MARGIN_MIN_PX);
            boolean singleWing = hasHoriz
                    ? ((leftW < EDGE_MARGIN_MIN_PX && rightW >= EDGE_MARGIN_MIN_PX)
                            || (rightW < EDGE_MARGIN_MIN_PX && leftW >= EDGE_MARGIN_MIN_PX))
                    : ((topH < EDGE_MARGIN_MIN_PX && bottomH >= EDGE_MARGIN_MIN_PX)
                            || (bottomH < EDGE_MARGIN_MIN_PX && topH >= EDGE_MARGIN_MIN_PX));

            OUTPUT_RESOURCES.applyMirrorLayout(SkyBridgeDaemon.CONFIG.physicalWidth(),SkyBridgeDaemon.CONFIG.physicalHeight(),curD0W,curD0H,mirX,mirY,mirW,mirH,fit,
                    sMirrorSideMode,EDGE_MARGIN_MIN_PX,leftW,topH,hasHoriz,hasVert,singleWing);

            if (notifyOnChange && changed) {
                notifyHelperSync();
            }
            return changed;
        } catch (Throwable t) {
            t.printStackTrace();
            return false;
        }
    }

    private static boolean applySurfaceTransform(){
        return OUTPUT_RESOURCES.applyDesktopTransform(SkyBridgeDaemon.CONFIG.physicalWidth(),SkyBridgeDaemon.CONFIG.physicalHeight(),SkyBridgeDaemon.CONFIG.virtualWidth(),SkyBridgeDaemon.CONFIG.virtualHeight(),normalizeRot(SkyBridgeDaemon.CONFIG.rotation()));
    }

    private static boolean reassert(){
        try{
            if(sExtId<=0||OUTPUT_RESOURCES.getRootSc()==null||SkyBridgeDaemon.ANDROID_SERVICES.wm()==null||SkyBridgeDaemon.ANDROID_SERVICES.mReplaceContent()==null||findExternalDisplay()==null)
                return legacyProjectionAccepted=false;
            return legacyProjectionAccepted=OUTPUT_RESOURCES.reassert(SkyBridgeDaemon.ANDROID_SERVICES.wm(),SkyBridgeDaemon.ANDROID_SERVICES.mReplaceContent(),sExtId);
        }catch(Throwable failure){return legacyProjectionAccepted=false;}
    }

    /** Fail closed and require the user to select a fresh legacy attempt, not an endless hidden-API retry. */
    private static void failedLegacyAttach(String code) {
        System.err.println("EXTBRIDGE_LEGACY_ATTACH_FAILED "+code);
        legacySuspended=true;
        if(displaySession!=null)displaySession.suspend();
        cleanupDisplay(true);
        legacyTarget=null;
        notifyHelperSync();
    }

    private static final com.extbridge.daemon.service.LegacyRestoreService legacyRestore =
            com.extbridge.daemon.app.LegacyRestoreGraph.create(new com.extbridge.daemon.repo.LegacyRestoreRepository(){
                public boolean shuttingDown(){return sShuttingDown;}
                public boolean cleanupDoneOnShutdown(){return sCleanupDoneOnShutdown;}
                public void markCleanupDoneOnShutdown(){sCleanupDoneOnShutdown=true;}
                public void invalidateProjection(){++resourceGeneration;legacyProjectionAccepted=false;}
                public void unregisterMirrorListener(){unregisterMirrorDisplayListener();}
                public boolean externalUnplugged(){return findExternalDisplay()==null;}
                public void clearSideAttempt(){sSideVdAttempted=false;}
                public boolean brightnessRestorePending(){return SCREEN_DIM.restorePending();}
                public void restoreBrightness(){setMainScreenDim(0);}
                public boolean oldGestureTargetValid(){
                    return sMirrorMode == 1
                        ? (POINTER.dragDisplay() == 0 || (OUTPUT_RESOURCES.getSideVd() != null && OUTPUT_RESOURCES.getSideVd().getDisplay() != null && OUTPUT_RESOURCES.getSideVd().getDisplay().isValid()))
                        : (OUTPUT_RESOURCES.getVd() != null && OUTPUT_RESOURCES.getVd().getDisplay() != null && OUTPUT_RESOURCES.getVd().getDisplay().isValid());
                }
                public void releaseOldGesture(){releaseStaleMouseDragOnHelperDeath();}
                public void clearGestureLocally(){
                    POINTER.clearGesture();
                }
                public void stopMirrorCursor(){stopMirrorCursorPoller();}
                public void unbindInput(){SkyBridgeDaemon.unbindInput();}
                public int externalId(){return sExtId;}
                public int desktopId(){return sVdId;}
                public void unbindWindowManager(boolean unbindWm,int prevExtId){
                    try {
                        if (unbindWm && prevExtId > 0 && legacyTarget != null && legacyTarget.id == prevExtId
                                && displaySession != null && displaySession.matches(prevExtId,legacyTarget.generation)
                                && com.extbridge.common.repo.manager.AndroidScreenRepository.matchesLegacy(sDm.getDisplay(prevExtId),legacyTarget)
                                && SkyBridgeDaemon.ANDROID_SERVICES.wm() != null && SkyBridgeDaemon.ANDROID_SERVICES.mReplaceContent() != null) {
                            try {
                                SkyBridgeDaemon.ANDROID_SERVICES.mReplaceContent().invoke(SkyBridgeDaemon.ANDROID_SERVICES.wm(), prevExtId, null);
                            } catch (Throwable t) {
                                System.err.println("EXTBRIDGE_UNBIND_WM_ERR extId=" + prevExtId + ": " + t);
                            }
                        }
                    } catch (Throwable ignored) {}
                }
                public void releaseVirtuals(){
                    OUTPUT_RESOURCES.releaseDesktop(sVdId);
                    sCreatedVdW=0;
                    sCreatedVdH=0;
                    OUTPUT_RESOURCES.releaseSide(sSideVdId);
                }
                public void releaseQueues(){OUTPUT_RESOURCES.releaseQueues();}
                public void releaseSurfaces(){OUTPUT_RESOURCES.releaseSurfaces();}
                public void releaseLayers(){OUTPUT_RESOURCES.releaseLayers();}
                public void clearProjectionState(){
                    sExtId = -1;
                    sVdId = -1;
                    sSideVdId = -1;
                    sMirW = 0;
                    sMirH = 0;
                    sMirGeom = new MirrorGeometry(0, 0, 0, 0, 0, 0);
                    sLastAppliedMirSideMode = -1;
                    sVdUniqueId = null;
                    sRenderMode = "NONE";
                }
                public boolean mirrorMode(){return sMirrorMode==1;}
                public boolean splitActive(){return SPLIT.active();}
                public void exitSplitAndRestore(){try{SkyBridgeDaemon.exitSplitAndRestore(false);}catch(Throwable ignored){}}
                public void clearSplitState(){SPLIT.clear();}
                public void restoreGlobalFullscreen(){restoreGlobalFullscreenPrefs();}
                public void resetAppCompat(){resetAppFullscreenCompatAll();}
            });

    private static void cleanupDisplay(boolean unbindWm) {
        synchronized (sDisplayLock) {
            legacyRestore.cleanup(unbindWm);
        }
    }

    private static void liveResizeOrRebuild() {
        boolean orientationAspectFlipped = (OUTPUT_RESOURCES.getVd() != null && sCreatedVdW > 0 && sCreatedVdH > 0)
                && ((sCreatedVdW > sCreatedVdH) != (SkyBridgeDaemon.CONFIG.virtualWidth() > SkyBridgeDaemon.CONFIG.virtualHeight()));
        if (orientationAspectFlipped) {
            // Android VirtualDisplayDevice letterboxes if landscape<->portrait flips via resize() while
            // display rotation is frozen at 0; rebuild VD natively at the new aspect and migrate tasks!
            ArrayList<Integer> prevTasks = collectExtUserTaskIds(sVdId);
            sForceRebuild = true;
            tick();
            if (sVdId > 0 && !prevTasks.isEmpty() && SkyBridgeDaemon.ANDROID_SERVICES.atm() != null) {
                for(int tid:prevTasks)TASK_ACTIONS.moveExisting(tid,sVdId);
            }
            notifyHelperSync();
            return;
        }
        if (OUTPUT_RESOURCES.getVd() != null && "BBQ".equals(sRenderMode) && OUTPUT_RESOURCES.getMirrorSc() != null) {
            Object newBbq = null;
            Surface newSurf = null;
            boolean swapped = false;
            try {
                Class<?> scCls = Class.forName("android.view.SurfaceControl");
                Class<?> bbqCls = Class.forName("android.graphics.BLASTBufferQueue");
                Object oldBbq = OUTPUT_RESOURCES.getBbq();
                Surface oldSurf = OUTPUT_RESOURCES.getSurf();

                newBbq = bbqCls.getConstructor(String.class, boolean.class).newInstance("ExtBBQ", true);
                bbqCls.getMethod("update", scCls, int.class, int.class, int.class).invoke(newBbq, OUTPUT_RESOURCES.getMirrorSc(), SkyBridgeDaemon.CONFIG.virtualWidth(), SkyBridgeDaemon.CONFIG.virtualHeight(), 1);
                newSurf = (Surface) bbqCls.getMethod("createSurface").invoke(newBbq);
                if (newSurf != null && Build.VERSION.SDK_INT >= 30) {
                    try { newSurf.setFrameRate(SkyBridgeDaemon.CONFIG.virtualFps(), Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE); } catch (Throwable ignored) {}
                }
                OUTPUT_RESOURCES.getVd().resize(SkyBridgeDaemon.CONFIG.virtualWidth(), SkyBridgeDaemon.CONFIG.virtualHeight(), SkyBridgeDaemon.CONFIG.dpi());
                OUTPUT_RESOURCES.getVd().setSurface(newSurf);
                applyDisplayLocalImePolicy(sVdId);

                OUTPUT_RESOURCES.setBbq(newBbq);
                OUTPUT_RESOURCES.setSurf(newSurf);
                swapped = true;
                if (oldSurf != null) try { oldSurf.release(); } catch (Throwable ignored) {}
                if (oldBbq != null) try { bbqCls.getMethod("destroy").invoke(oldBbq); } catch (Throwable ignored) {}

                applySurfaceTransform();
                if (sHandler != null) postForLease(SkyBridgeDaemon::applySurfaceTransform, 150);
                POINTER.limit(SkyBridgeDaemon.CONFIG.virtualWidth()-1f,SkyBridgeDaemon.CONFIG.virtualHeight()-1f);
                reassert();
                if (SPLIT.active()) {
                    if (sHandler != null) {
                        postForLease(() -> relayoutSplitTasks(false), 300L);
                        postForLease(() -> relayoutSplitTasks(false), 900L);
                        postForLease(() -> relayoutSplitTasks(false), 1850L);
                    } else {
                        relayoutSplitTasks(false);
                    }
                }
                notifyHelperSync();
                System.out.println("EXTBRIDGE_RESIZED " + SkyBridgeDaemon.CONFIG.virtualWidth() + "x" + SkyBridgeDaemon.CONFIG.virtualHeight() + "@" + SkyBridgeDaemon.CONFIG.dpi() + "fps=" + SkyBridgeDaemon.CONFIG.virtualFps() + " rot=" + (SkyBridgeDaemon.CONFIG.rotation() * 90));
                return;
            } catch (Throwable t) {
                t.printStackTrace();
                if (!swapped) {
                    if (newSurf != null) try { newSurf.release(); } catch (Throwable ignored) {}
                    if (newBbq != null) try { newBbq.getClass().getMethod("destroy").invoke(newBbq); } catch (Throwable ignored) {}
                }
            }
        }
        sForceRebuild = true;
        notifyHelperSync();
    }

    private static final com.extbridge.daemon.repo.manager.AndroidInputEventRepository INPUT_EVENTS =
            com.extbridge.daemon.app.InputEventGraph.create(()->SkyBridgeDaemon.ANDROID_SERVICES.iIm(),()->SkyBridgeDaemon.ANDROID_SERVICES.mInjectInput(),()->SkyBridgeDaemon.ANDROID_SERVICES.mSetDisplayId(),status->sLastInjectStatus=status);

    private static void injectKey(int keyCode, int metaState) {
        long lease=resourceGeneration;
        synchronized(sDisplayLock) {
            if(lease!=resourceGeneration||!legacyProjectionAccepted||legacySuspended||sExtId<=0||findExternalDisplay()==null) {
                sLastInjectStatus=-2;
                return;
            }
            KEYBOARD.key(keyCode,metaState);
        }
    }

    private static void injectAscii(String text) {
        long lease=resourceGeneration;
        synchronized(sDisplayLock) {
            if(lease!=resourceGeneration||!legacyProjectionAccepted||legacySuspended||sExtId<=0||findExternalDisplay()==null) {
                sLastInjectStatus=-2;
                return;
            }
            KEYBOARD.ascii(text);
        }
    }

    private static void injectMouseAction(int type, float a1, float a2) {
        long lease=resourceGeneration;
        synchronized(sDisplayLock) {
            if(lease!=resourceGeneration||!legacyProjectionAccepted||legacySuspended||sExtId<=0||findExternalDisplay()==null) {
                sLastInjectStatus=-2;
                return;
            }
            POINTER.mouse(type,a1,a2);
        }
    }

    private static void postForLease(Runnable action,long delay) {
        Handler handler=sHandler;
        if(handler==null)return;
        long lease=resourceGeneration;
        handler.postDelayed(()->{
            synchronized(sDisplayLock) {
                if(lease==resourceGeneration&&!sShuttingDown&&!legacySuspended&&sExtId>0)action.run();
            }
        },delay);
    }

    private static void scheduleForLease(Runnable action,long delay) {
        long lease=resourceGeneration;
        sBgSchedExec.schedule(()->{
            synchronized(sDisplayLock) {
                if(lease==resourceGeneration&&!sShuttingDown&&!legacySuspended&&sExtId>0)action.run();
            }
        },delay,TimeUnit.MILLISECONDS);
    }

    private static void scheduleMirrorSideClickPostChecks() {
        if (sHandler == null || sShuttingDown) return;
        postForLease(SkyBridgeDaemon::reassertDisplay0FocusForMirrorCapture, 22L);
        postForLease(SkyBridgeDaemon::reassertDisplay0FocusForMirrorCapture, 85L);
        final int checkSideVdId = sSideVdId;
        if (checkSideVdId > 0) {
            scheduleForLease(() -> rescueStrayTasksOnSideVd(checkSideVdId), 35L);
            scheduleForLease(() -> rescueStrayTasksOnSideVd(checkSideVdId), 110L);
            scheduleForLease(() -> rescueStrayTasksOnSideVd(checkSideVdId), 280L);
        }
    }

    private static void handleSideDirectTouch(int action, float sx, float sy) {
        long lease=resourceGeneration;
        synchronized(sDisplayLock) {
            if(lease!=resourceGeneration||!legacyProjectionAccepted||legacySuspended||sExtId<=0||findExternalDisplay()==null) {
                sLastInjectStatus=-2;
                return;
            }
            POINTER.sideTouch(action,sx,sy);
        }
    }

    private static boolean handleCapturedMirrorMouse(int actionType, float a1, float a2, float a3) {
        long lease=resourceGeneration;
        synchronized(sDisplayLock) {
            if(lease!=resourceGeneration||!legacyProjectionAccepted||legacySuspended||sExtId<=0||findExternalDisplay()==null) {
                sLastInjectStatus=-2;
                return false;
            }
            return POINTER.capturedMouse(actionType,a1,a2,a3);
        }
    }

    private static boolean isAllowedLaunchTarget(String pkg, String cls) { return TASK_AUTHORITY.allowedLaunch(pkg,cls); }

    private static void launchLauncher() {
        launchComponentOnVd("com.extbridge.helper.sky0458", "com.extbridge.helper.sky0458.LauncherActivity");
    }

    private static final com.extbridge.daemon.service.HelperIdentityService HELPER_IDENTITY =
            com.extbridge.daemon.app.HelperIdentityGraph.create(()->sCtx,EXPECTED_HELPER_CERT_SHA256);
    private static int getVerifiedHelperUid(){return HELPER_IDENTITY.verifiedUid();}
    private static final com.extbridge.daemon.repo.manager.AndroidHelperTransport HELPER_TRANSPORT =
            new com.extbridge.daemon.repo.manager.AndroidHelperTransport(()->sCtx,SkyBridgeDaemon::getVerifiedHelperUid);

    private static Bundle callHelperProvider(String method, Bundle extras){return HELPER_TRANSPORT.callHelperProvider(method, extras);}

    private static Context fixShellContext(Context base){return com.extbridge.daemon.repo.manager.AndroidHelperTransport.fixShellContext(base);}

    private static String getModesSummary() {
        try {
            Display ext = findExternalDisplay();
            if (ext == null) return "";
            Display.Mode[] modes = ext.getSupportedModes();
            if (modes == null) return "";
            StringBuilder sb = new StringBuilder();
            for (Display.Mode m : modes) {
                if (sb.length() > 0) sb.append(";");
                sb.append(m.getModeId()).append(":")
                  .append(m.getPhysicalWidth()).append("x").append(m.getPhysicalHeight())
                  .append("@").append(String.format(java.util.Locale.US, "%.1f", m.getRefreshRate()));
            }
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static boolean isTrustedCaller(int callingUid){
        return com.extbridge.common.service.PeerTrustService.daemonCaller(callingUid,android.os.Process.myUid(),SkyBridgeDaemon::getVerifiedHelperUid);
    }

    // Temporary adapter over pre-existing generation-fenced input runtime. No new input authority.
    private static final com.extbridge.daemon.controller.LegacyInputWireController legacyInputWire =
            com.extbridge.daemon.app.LegacyInputGraph.create(new com.extbridge.daemon.repo.LegacyInputCommands() {
                public int getMode(){return INPUT_ROUTING.mode();}
                public void setModeAndSync(int mode){INPUT_ROUTING.setModeAndSync(mode);}
                public void back(){injectKey(KeyEvent.KEYCODE_BACK,0);}
                public void home(){injectKey(KeyEvent.KEYCODE_HOME,0);}
                public void mouse(int action,float a1,float a2){injectMouseAction(action,a1,a2);}
                public void key(int keyCode,int metaState){injectKey(keyCode,metaState);}
                public void ascii(String text){injectAscii(text);}
                public void paste(boolean controlV){
                    if(controlV)injectKey(KeyEvent.KEYCODE_V,KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON);
                    else injectKey(KeyEvent.KEYCODE_PASTE,0);
                }
                public void sideTouch(int action,float x,float y){handleSideDirectTouch(action,x,y);}
                public boolean capturedMouse(int action,float a1,float a2,float a3){return handleCapturedMirrorMouse(action,a1,a2,a3);}
                public boolean edgeHover(float x,float y){return triggerEdgeHoverEntry(x,y);}
                public int cursorX(){return Math.round(POINTER.x());}
                public int cursorY(){return Math.round(POINTER.y());}
                public int lastInjectionStatus(){return sLastInjectStatus;}
            });

    private static final com.extbridge.daemon.controller.LegacyOutputWireController legacyOutputWire =
            com.extbridge.daemon.app.LegacyOutputCommandGraph.create(new com.extbridge.daemon.repo.LegacyOutputCommands(){
                public com.extbridge.daemon.model.LegacyOutputStatus status(){
                    int cx, cy;
                    float[] position=POINTER.position();cx=Math.round(position[0]);cy=Math.round(position[1]);
                    int splitAct, splitRatioPct;
                    String s0, s1;
                    com.extbridge.daemon.model.SplitDesktopState split=SPLIT.state();
                    splitAct=split.active?1:0;splitRatioPct=Math.round(split.ratio*100f);s0=split.slot0;s1=split.slot1;
                    MirrorGeometry g = sMirGeom;
                    com.extbridge.daemon.model.LegacyOutputStatus st=new com.extbridge.daemon.model.LegacyOutputStatus();
                    st.extId=sExtId;
                    st.vdId=sVdId;
                    st.physW=SkyBridgeDaemon.CONFIG.physicalWidth();
                    st.physH=SkyBridgeDaemon.CONFIG.physicalHeight();
                    st.physFpsX100=Math.round(SkyBridgeDaemon.CONFIG.physicalFps() * 100f);
                    st.virtW=sMirrorMode == 1 ? SkyBridgeDaemon.CONFIG.physicalWidth() : SkyBridgeDaemon.CONFIG.virtualWidth();
                    st.virtH=sMirrorMode == 1 ? SkyBridgeDaemon.CONFIG.physicalHeight() : SkyBridgeDaemon.CONFIG.virtualHeight();
                    st.virtDpi=SkyBridgeDaemon.CONFIG.dpi();
                    st.virtFpsX100=Math.round(SkyBridgeDaemon.CONFIG.virtualFps() * 100f);
                    st.inputMode=INPUT_ROUTING.mode();
                    st.cursorX=cx;
                    st.cursorY=cy;
                    st.lastInputCount=INPUT_ROUTING.count();
                    st.modesSummary=getModesSummary();
                    st.renderMode=sRenderMode;
                    st.mirrorMode=sMirrorMode;
                    st.fullscreenPolicy=sFullscreenPolicy;
                    st.rotation=SkyBridgeDaemon.CONFIG.rotation();
                    st.lastInjectStatus=sLastInjectStatus;
                    st.splitActive=splitAct;
                    st.splitRatioPct=splitRatioPct;
                    st.slot0=s0;
                    st.slot1=s1;
                    st.sideMode=sMirrorSideMode;
                    st.sideId=sSideVdId;
                    st.d0W=g.d0W;
                    st.d0H=g.d0H;
                    st.mirX=g.mirX;
                    st.mirY=g.mirY;
                    st.mirW=g.mirW;
                    st.mirH=g.mirH;
                    return st;
                }
                public boolean applyConfig(int w,int h,int dpi,int fpsX100,int phys,int rotation){return SkyBridgeDaemon.applyConfig(w,h,dpi,fpsX100,phys,rotation);}
                public int lastPhysicalResult(){return SkyBridgeDaemon.CONFIG.lastPhysicalResult();}
                public int physicalWidth(){return SkyBridgeDaemon.CONFIG.physicalWidth();}
                public int physicalHeight(){return SkyBridgeDaemon.CONFIG.physicalHeight();}
                public int physicalFpsX100(){return Math.round(SkyBridgeDaemon.CONFIG.physicalFps()*100f);}
                public void rebuild(){sForceRebuild=true;sSideVdAttempted=false;tick();}
                public void setMirrorMode(int req){
                    int prev = sMirrorMode;
                    sMirrorMode = (req < 0) ? (prev == 0 ? 1 : 0) : (req == 1 ? 1 : 0);
                    if (prev != sMirrorMode) {
                        sSideVdAttempted = false;
                        SPLIT.exitIfActive();
                    }
                    if (sMirrorMode != 1) {
                        saveConf();
                    }
                    tick();
                    notifyHelperSync();
                }
                public int mirrorMode(){return sMirrorMode;}
                public void setFullscreenPolicy(int req){
                    int next = (req < 0) ? (sFullscreenPolicy == 0 ? 1 : 0) : (req != 0 ? 1 : 0);
                    if (next != sFullscreenPolicy) {
                        sFullscreenPolicy = next;
                        saveConf();
                        if (sFullscreenPolicy == 0) {
                            resetAppFullscreenCompatAll();
                        }
                        if (sVdId > 0) {
                            applyDisplayFullscreenPolicy(sVdId, sFullscreenPolicy == 1);
                        }
                        if (sMirrorMode != 1 && OUTPUT_RESOURCES.getVd() != null) {
                            sForceRebuild = true;
                            tick();
                        }
                        notifyHelperSync();
                    }
                }
                public int fullscreenPolicy(){return sFullscreenPolicy;}
                public int setRotation(int req){return SkyBridgeDaemon.setRotation(req);}
                public void setSideMode(int req){
                    int prev = sMirrorSideMode;
                    int next = (req < 0) ? ((prev + 1) % 4) : Math.max(0, Math.min(3, req));
                    if (next != prev) {
                        sMirrorSideMode = next;
                        sSideVdAttempted = false;
                        saveConf();
                        if (sMirrorMode == 1) {
                            if ((prev == 0) != (next == 0)) {
                                sForceRebuild = true;
                            }
                            tick();
                        }
                        notifyHelperSync();
                    }
                }
                public int sideMode(){return sMirrorSideMode;}
                public void beginShutdown(){sShuttingDown=true;cleanupDisplay(true);}
                public void scheduleExit(){new Thread(()->{SystemClock.sleep(80);System.exit(0);}).start();}
            });

    private static final com.extbridge.daemon.service.TaskAuthorityService TASK_AUTHORITY=
        com.extbridge.daemon.app.TaskAuthorityGraph.create(()->sCtx,()->SkyBridgeDaemon.ANDROID_SERVICES.atm(),SkyBridgeDaemon::getVerifiedHelperUid,()->sVdId);
    private static final com.extbridge.daemon.controller.LegacyTaskWireController legacyTaskWire =
            com.extbridge.daemon.app.LegacyTaskCommandGraph.create(new com.extbridge.daemon.repo.LegacyTaskCommands(){
                public boolean useHalfPicker(){return SPLIT.halfPicker();}
                public void launchLauncher(){SkyBridgeDaemon.launchLauncher();}
                public boolean launchComponent(String pkg,String cls){return launchComponentOnVd(pkg,cls);}
                public java.util.List<com.extbridge.daemon.model.TaskFacts.Row> tasks(){return listLegacyTasks();}
                public boolean switchToTask(int tid,String pkg){return switchToTaskOnVd(tid,pkg);}
                public boolean removeTask(int tid){return removeTaskById(tid);}
                public int appMode(String pkg){return getAppMode(pkg);}
                public boolean mirrorMode(){return sMirrorMode==1;}
                public void applyAppModeCompat(String pkg,int mode){SkyBridgeDaemon.applyAppModeCompat(pkg,mode,false);}
                public Map<String,Integer> appModes(){return APP_COMPAT.modes();}
                public boolean setAppMode(String pkg,int mode,int restart){return APP_COMPAT.set(pkg,mode,restart);}
                public void resetAppModes(){APP_COMPAT.resetAll();}
                public boolean splitAction(int action,int arg,String pkg,String cls){return handleSplitAction(action,arg,pkg,cls);}
                public com.extbridge.daemon.model.LegacySplitStatus splitStatus(){
                    MirrorGeometry g=sMirGeom;
                    com.extbridge.daemon.model.LegacySplitStatus st=new com.extbridge.daemon.model.LegacySplitStatus();
                    com.extbridge.daemon.model.SplitDesktopState split=SPLIT.state();
                    st.active=split.active?1:0;st.ratioPct=Math.round(split.ratio*100f);st.slot0=split.slot0;st.slot1=split.slot1;
                    st.sideMode=sMirrorSideMode;
                    st.sideId=sSideVdId;
                    st.d0W=g.d0W;
                    st.d0H=g.d0H;
                    st.mirX=g.mirX;
                    st.mirY=g.mirY;
                    st.mirW=g.mirW;
                    st.mirH=g.mirH;
                    return st;
                }
                public int setTaskWindowMode(int tid,String pkg,int enableFreeform){return setTaskLiveWindowMode(tid,pkg,enableFreeform);}
                public boolean minimize(int tid,String pkg){return minimizeToExtHome(tid,pkg);}
            });

    private static final com.extbridge.daemon.controller.LegacySystemWireController legacySystemWire =
            com.extbridge.daemon.app.LegacySystemCommandGraph.create(new com.extbridge.daemon.repo.LegacySystemCommands(){
                public com.extbridge.daemon.model.LegacySystemStatus status(){return readLegacySystemStatus();}
                public boolean action(int act,int arg,String value){return execSysAction(act,arg,value);}
                public com.extbridge.daemon.model.LegacyTelemetryStatus telemetry(){return readLegacyTelemetryStatus();}
                public boolean grantWidgetBind(){return grantAppWidgetBind();}
            });

    private static final com.extbridge.daemon.controller.LegacyGraphicsWireController legacyGraphicsWire =
            com.extbridge.daemon.app.LegacyGraphicsCommandGraph.create(
                new com.extbridge.daemon.repo.manager.AndroidLegacyGraphicsRepository(
                    new com.extbridge.daemon.repo.manager.AndroidLegacyGraphicsRepository.Access(){
                        public boolean isValidPackageName(String pkg){return SkyBridgeDaemon.isValidPackageName(pkg);}
                        public int findTaskIdForPkg(String pkg){return SkyBridgeDaemon.findTaskIdForPkg(pkg);}
                        public boolean isTaskAllowedForExtControl(int tid,String pkg,boolean block){return SkyBridgeDaemon.isTaskAllowedForExtControl(tid,pkg,block);}
                        public Rect getTaskBounds(int tid){return SkyBridgeDaemon.getTaskBounds(tid);}
                        public Object invokeTaskSnapshotRaw(int tid,boolean live){return SkyBridgeDaemon.invokeTaskSnapshotRaw(tid,live);}
                        public byte[] getWallpaperBytes(boolean force){return SkyBridgeDaemon.getWallpaperBytes(force);}
                    }));

    private static boolean isProtectedSystemTaskPkg(String pkg) { return com.extbridge.daemon.service.TaskAuthorityService.protectedTask(pkg); }

    private static boolean isTaskAllowedForExtControl(int taskId, String expectedPkg, boolean blockDisplay0Settings) { return TASK_AUTHORITY.allowedTask(taskId,expectedPkg,blockDisplay0Settings); }

    private static final com.extbridge.daemon.repo.manager.AndroidWallpaperRepository WALLPAPER =
            new com.extbridge.daemon.repo.manager.AndroidWallpaperRepository(()->sCtx);
    private static byte[] getWallpaperBytes(boolean force){return WALLPAPER.getWallpaperBytes(force);}

    private static int readIntField(Object obj, String name, int def) {
        return com.extbridge.daemon.repo.manager.TaskReflection.readIntField(obj,name,def);
    }

    private static boolean readBoolField(Object obj, String name, boolean def) {
        return com.extbridge.daemon.repo.manager.TaskReflection.readBoolField(obj,name,def);
    }

    private static Object readObjField(Object obj, String name) {
        return com.extbridge.daemon.repo.manager.TaskReflection.readObjField(obj,name);
    }

    private static String extractTaskPkg(Object info) {
        return com.extbridge.daemon.repo.manager.TaskReflection.extractTaskPkg(info);
    }

    private static boolean shouldSkipTaskPkg(String pkg) {
        return com.extbridge.daemon.domain.TaskListDomain.skip(pkg);
    }

    private static List<?> invokeTaskQuery(String name) {
        return com.extbridge.daemon.repo.manager.TaskReflection.invokeTaskQuery(SkyBridgeDaemon.ANDROID_SERVICES.atm(),name);
    }

    private static java.util.List<com.extbridge.daemon.model.TaskFacts.Row> listLegacyTasks() {
        com.extbridge.daemon.service.TaskListService tasks=com.extbridge.daemon.app.TaskListGraph.create(SkyBridgeDaemon.ANDROID_SERVICES.atm());
        Map<String,Integer> modes=APP_COMPAT.modes();
        com.extbridge.daemon.model.SplitDesktopState split=SPLIT.state();
        java.util.List<com.extbridge.daemon.model.TaskFacts.Row> rows=tasks.list(sVdId,split.active,split.slot0,split.slot1,modes);
        return rows;
    }

    private static float clampSplitRatio(float r) {
        return DisplaySettings.splitRatio(r);
    }

    private static Rect calcSplitRect(int slot, float ratio) {
        int[] r = DisplaySettings.splitRect(SkyBridgeDaemon.CONFIG.virtualWidth(),SkyBridgeDaemon.CONFIG.virtualHeight(),SPLIT_GAP_PX,slot,ratio);
        return new Rect(r[0],r[1],r[2],r[3]);
    }

    private static int findTaskIdForPkg(String pkg) { return TASK_AUTHORITY.findTaskId(pkg); }

    private static String runCmdOut(String... cmd) {
        return com.extbridge.daemon.repo.manager.ShellCommandRunner.run(cmd);
    }

    private static final com.extbridge.daemon.service.ScreenDimService SCREEN_DIM=
        com.extbridge.daemon.app.ScreenDimGraph.create(DIM_BACKUP_PATH,()->sCtx,()->sDm,
            ()->!legacySuspended&&legacyProjectionAccepted&&sExtId>0&&findExternalDisplay()!=null,
            SkyBridgeDaemon::restoreDimFocus,SkyBridgeDaemon::runCmdOut);
    private static void restoreDimFocus(){
                    if (sMirrorMode == 0 && sVdId > 0 && INPUT_ROUTING.mode() != 0) {
                        final int targetVd = sVdId;
                        if (sHandler != null) {
                            postForLease(() -> {
                                if (sMirrorMode == 0 && sVdId == targetVd && INPUT_ROUTING.mode() != 0) {
                                    focusDisplayForKey(targetVd);
                                }
                            }, 60L);
                        } else {
                            focusDisplayForKey(targetVd);
                        }
                    }

    }
    private static void restoreOrphanScreenDimBackup(){SCREEN_DIM.restoreOrphan();}
    private static boolean setMainScreenDim(int arg){return SCREEN_DIM.set(arg);}

    private static final com.extbridge.daemon.service.SystemRuntimeService SYSTEM_RUNTIME=
        com.extbridge.daemon.app.SystemRuntimeGraph.create(()->sCtx,()->SkyBridgeDaemon.ANDROID_SERVICES.atm(),()->SkyBridgeDaemon.ANDROID_SERVICES.mStartActivity(),()->sVdId,
            SkyBridgeDaemon::getVerifiedHelperUid,SCREEN_DIM::dimmed,SkyBridgeDaemon::setMainScreenDim,SkyBridgeDaemon::runCmdOut);
    private static final com.extbridge.daemon.service.MirrorTelemetryService MIRROR_TELEMETRY=
        com.extbridge.daemon.app.MirrorTelemetryGraph.create(()->sCtx,SYSTEM_RUNTIME::bluetoothName,SkyBridgeDaemon::runCmdOut);
    private static com.extbridge.daemon.model.LegacySystemStatus readLegacySystemStatus(){return SYSTEM_RUNTIME.status();}
    private static boolean execSysAction(int act,int arg,String str){return SYSTEM_RUNTIME.action(act,arg,str);}
    private static boolean grantAppWidgetBind(){return SYSTEM_RUNTIME.grantWidget();}
    private static com.extbridge.daemon.model.LegacyTelemetryStatus readLegacyTelemetryStatus(){return MIRROR_TELEMETRY.status();}

    private static final com.extbridge.daemon.service.TaskWindowService TASK_WINDOW=
        com.extbridge.daemon.app.TaskWindowGraph.create(()->SkyBridgeDaemon.ANDROID_SERVICES.atm(),()->sVdId,SkyBridgeDaemon::runCmdOut);
    private static final com.extbridge.daemon.repo.manager.AndroidTaskSnapshotRepository TASK_SNAPSHOT=
        new com.extbridge.daemon.repo.manager.AndroidTaskSnapshotRepository(()->SkyBridgeDaemon.ANDROID_SERVICES.atm());
    private static com.extbridge.daemon.model.TaskRect toTaskRect(Rect r){
        return r==null?null:new com.extbridge.daemon.model.TaskRect(r.left,r.top,r.right,r.bottom);
    }
    private static int getTaskWindowingMode(int id){return TASK_WINDOW.mode(id);}
    private static Rect getTaskBounds(int id){
        com.extbridge.daemon.model.TaskRect r=TASK_WINDOW.bounds(id);
        return r==null?null:new Rect(r.left,r.top,r.right,r.bottom);
    }
    private static void forceTaskWindowingMode(int id,int mode){TASK_WINDOW.forceMode(id,mode);}
    private static void detachFreeformAndEnsureFullscreen(int id,boolean sync){TASK_WINDOW.detachFullscreen(id,sync,SkyBridgeDaemon.CONFIG.virtualWidth(),SkyBridgeDaemon.CONFIG.virtualHeight());}
    private static void ensureTaskResizeableAndMultiWindow(int id,Rect r){ensureTaskResizeableAndMultiWindow(id,r,false);}
    private static void ensureTaskResizeableAndMultiWindow(int id,Rect r,boolean force){TASK_WINDOW.multiWindow(id,toTaskRect(r),force);}
    private static boolean bringSplitTaskFront(int id,Rect r){return TASK_WINDOW.bringSplitFront(id,toTaskRect(r));}
    private static boolean removeTaskRaw(int id){return TASK_WINDOW.remove(id);}
    private static Object invokeTaskSnapshotRaw(int id,boolean live){return TASK_SNAPSHOT.snapshot(id,live);}

    private static final com.extbridge.daemon.service.SplitDesktopService SPLIT=
        com.extbridge.daemon.app.SplitDesktopGraph.create(()->sCtx,()->SkyBridgeDaemon.ANDROID_SERVICES.atm(),()->SkyBridgeDaemon.ANDROID_SERVICES.mStartActivity(),()->sVdId,
        new com.extbridge.daemon.repo.SplitRuntimeRepository(){
            public long uptime(){return SystemClock.uptimeMillis();}
            public boolean protectedPackage(String pkg){return isProtectedSystemTaskPkg(pkg);}
            public boolean allowedCompat(String pkg){return shouldCompatOverridePkg(pkg);}
            public boolean allowedLaunch(String pkg,String cls){return isAllowedLaunchTarget(pkg,cls);}
            public boolean allowedTask(int id,String pkg,boolean b){return isTaskAllowedForExtControl(id,pkg,b);}
            public int findTask(String pkg){return findTaskIdForPkg(pkg);}
            public int mode(String pkg){return getAppMode(pkg);}
            public int taskWindowMode(int id){return TASK_WINDOW.mode(id);}
            public com.extbridge.daemon.model.TaskRect taskBounds(int id){return TASK_WINDOW.bounds(id);}
            public com.extbridge.daemon.model.TaskRect splitBounds(int slot,float ratio){return toTaskRect(calcSplitRect(slot,ratio));}
            public float clampRatio(float ratio){return clampSplitRatio(ratio);}
            public int width(){return SkyBridgeDaemon.CONFIG.virtualWidth();}public int height(){return SkyBridgeDaemon.CONFIG.virtualHeight();}
            public void compat(String pkg,int mode,boolean force){applyAppModeCompat(pkg,mode,force);}
            public void fullscreen(int id,boolean sync){detachFreeformAndEnsureFullscreen(id,sync);}
            public void multiWindow(int id,com.extbridge.daemon.model.TaskRect b,boolean force){TASK_WINDOW.multiWindow(id,b,force);}
            public boolean bringFront(int id,com.extbridge.daemon.model.TaskRect b){return TASK_WINDOW.bringSplitFront(id,b);}
            public void post(Runnable r,long delay){if(sHandler!=null)postForLease(r,delay);}
            public void notifyHelper(){notifyHelperSync();}
            public boolean switchTask(int id,String pkg){return switchToTaskOnVd(id,pkg);}
        });
    private static int findExtLauncherTaskId(){return SPLIT.launcherTask();}
    private static boolean handleSplitAction(int a,int arg,String pkg,String cls){return SPLIT.action(a,arg,pkg,cls);}
    private static void ensureLauncherTaskFullscreenInBg(){SPLIT.fullscreenLauncher();}
    private static void relayoutSplitTasks(boolean front){SPLIT.relayout(front);}
    private static void detachPkgFromSplit(String pkg,int id){SPLIT.detach(pkg,id);}
    private static void exitSplitAndRestore(boolean focus){SPLIT.exit(focus);}

    private static com.extbridge.daemon.model.PointerGeometry toPointerGeometry(MirrorGeometry g){
        return new com.extbridge.daemon.model.PointerGeometry(g.d0W,g.d0H,g.mirX,g.mirY,g.mirW,g.mirH);
    }
    private static final com.extbridge.daemon.service.PointerMotionService POINTER=
        com.extbridge.daemon.app.PointerMotionGraph.create(new com.extbridge.daemon.repo.PointerRuntimeRepository(){
            public boolean validExternal(){return sExtId>0&&legacyProjectionAccepted&&!legacySuspended&&findExternalDisplay()!=null;}
            public boolean injectionAvailable(){return SkyBridgeDaemon.ANDROID_SERVICES.iIm()!=null&&SkyBridgeDaemon.ANDROID_SERVICES.mInjectInput()!=null;}
            public boolean schedulerAvailable(){return sHandler!=null;}
            public int mirrorMode(){return sMirrorMode;}public int mirrorSideMode(){return sMirrorSideMode;}
            public int desktopId(){return sVdId;}public int sideId(){return sSideVdId;}
            public int physicalW(){return SkyBridgeDaemon.CONFIG.physicalWidth();}public int physicalH(){return SkyBridgeDaemon.CONFIG.physicalHeight();}
            public int virtualW(){return SkyBridgeDaemon.CONFIG.virtualWidth();}public int virtualH(){return SkyBridgeDaemon.CONFIG.virtualHeight();}
            public com.extbridge.daemon.model.PointerGeometry geometry(){return toPointerGeometry(sMirGeom);}
            public boolean insideMain(float x,float y){return sMirGeom.inside(x,y);}
            public float[] map(boolean mirror,int target,float x,float y){
                MirrorGeometry g=sMirGeom;return mirror?new float[]{g.mapX(target,x,SkyBridgeDaemon.CONFIG.physicalWidth()),g.mapY(target,y,SkyBridgeDaemon.CONFIG.physicalHeight())}:new float[]{x,y};
            }
            public long uptime(){return SystemClock.uptimeMillis();}
            public boolean helperTopDisplay0(){return isHelperTopOnDisplay0();}
            public boolean cursorVisible(){return CURSOR_RENDERER.visible();}
            public void render(float x,float y,boolean pressing,boolean show){updateMirrorCursorSurface(x,y,pressing,show);}
            public void touch(int action,long now,long down,float x,float y,int target){INPUT_EVENTS.dispatchTouchMotionWithDownTime(action,now,down,x,y,target);}
            public void mouse(int action,long now,long down,float x,float y,int btn,int ab,float h,float v,int target)throws Exception{
                INPUT_EVENTS.dispatchMouseMotion(action,now,down,x,y,btn,ab,h,v,target);
            }
            public void post(Runnable r,long delay){postForLease(r,delay);}
            public void sidePostChecks(){scheduleMirrorSideClickPostChecks();}
            public void focus(int target){focusDisplayForKey(target);}
            public void reassertDisplay0(){reassertDisplay0FocusForMirrorCapture();}
            public void back(){injectKey(KeyEvent.KEYCODE_BACK,0);}
            public void notifyCapture(boolean enter,float x,float y){notifyMirrorEdgeCapture(enter,x,y);}
        });
    private static boolean triggerEdgeHoverEntry(float x,float y){return POINTER.hover(x,y);}
    private static void releaseStaleMouseDragOnHelperDeath(){POINTER.releaseStale();}

    private static final com.extbridge.daemon.repo.manager.AndroidExternalInputDevices EXTERNAL_INPUT_DEVICES=
        new com.extbridge.daemon.repo.manager.AndroidExternalInputDevices(()->sIm,()->SkyBridgeDaemon.ANDROID_SERVICES.mAddAssoc(),()->SkyBridgeDaemon.ANDROID_SERVICES.mRemAssoc());
    private static final com.extbridge.daemon.service.InputRoutingService INPUT_ROUTING=
        com.extbridge.daemon.app.InputRoutingGraph.create(new com.extbridge.daemon.repo.InputRoutingRepository(){
            public boolean available(){return EXTERNAL_INPUT_DEVICES.available();}
            public boolean addAvailable(){return EXTERNAL_INPUT_DEVICES.addAvailable();}
            public boolean removeAvailable(){return EXTERNAL_INPUT_DEVICES.removeAvailable();}
            public boolean validTarget(){return sExtId>=0&&legacyProjectionAccepted&&!legacySuspended&&findExternalDisplay()!=null;}
            public String uniqueId(){return sVdUniqueId;}
            public void visitDevices(java.util.function.Consumer<com.extbridge.daemon.model.ExternalInputDevice> visitor){EXTERNAL_INPUT_DEVICES.visitDevices(visitor);}
            public boolean cursorDevicePresent(){return EXTERNAL_INPUT_DEVICES.cursorDevicePresent();}
            public boolean bind(String descriptor,String id){return EXTERNAL_INPUT_DEVICES.bind(descriptor,id);}
            public boolean unbind(String descriptor){return EXTERNAL_INPUT_DEVICES.unbind(descriptor);}
            public int mirrorMode(){return sMirrorMode;}public int desktopId(){return sVdId;}
            public long uptime(){return SystemClock.uptimeMillis();}
            public boolean schedulerAvailable(){return sHandler!=null;}
            public void localImePolicy(int target){applyDisplayLocalImePolicy(target);}
            public void focus(int target){focusDisplayForKey(target);}
            public void post(Runnable r){if(sHandler!=null)sHandler.post(r);}
            public void notifyHelper(){notifyHelperSync();}
        });
    private static void unbindInput(){INPUT_ROUTING.unbind();}
    private static void syncInput(){INPUT_ROUTING.sync();}
    private static void checkInput(){INPUT_ROUTING.check();}
    private static boolean hasExternalCursorDevice(){return INPUT_ROUTING.cursorPresent();}

    private static final com.extbridge.daemon.repo.manager.AndroidMirrorCursorRenderer CURSOR_RENDERER=
        com.extbridge.daemon.app.MirrorCursorGraph.renderer(OUTPUT_RESOURCES,()->sHandler,()->sShuttingDown,
            POINTER::gestureActive,()->sMirrorMode,()->SkyBridgeDaemon.CONFIG.physicalWidth(),()->SkyBridgeDaemon.CONFIG.physicalHeight(),POINTER::position);
    private static final com.extbridge.daemon.repo.manager.AndroidMirrorCursorPoller CURSOR_POLLER=
        com.extbridge.daemon.app.MirrorCursorGraph.poller(()->sHandler,()->SkyBridgeDaemon.ANDROID_SERVICES.mGetCursorPos(),()->SkyBridgeDaemon.ANDROID_SERVICES.iIm(),
        new com.extbridge.daemon.repo.MirrorCursorPollCallbacks(){
            public boolean shuttingDown(){return sShuttingDown;}
            public boolean mirrorMode(){return sMirrorMode==1;}
            public boolean hasCursorSurface(){return OUTPUT_RESOURCES.getMirCursorSc()!=null;}
            public boolean captured(){return POINTER.captured();}
            public boolean physicalCursorPresent(){return hasExternalCursorDevice();}
            public com.extbridge.daemon.model.MirrorPollFacts geometry(){
                MirrorGeometry g=sMirGeom;return new com.extbridge.daemon.model.MirrorPollFacts(g.d0W,g.d0H,g.mirX,g.mirY,g.mirW,g.mirH);
            }
            public void resetSample(){POINTER.resetPoll();}
            public boolean sample(float x,float y,long now,com.extbridge.daemon.model.MirrorPollFacts g){
                return POINTER.pollSample(x,y,now,new com.extbridge.daemon.model.PointerGeometry(g.d0W,g.d0H,g.mirX,g.mirY,g.mirW,g.mirH));
            }
            public void checkDisplay0Size(){Point pt=readDisplay0RealSize();if(pt.x>0&&pt.y>0&&(pt.x!=sD0W||pt.y!=sD0H))updateMirrorGeometry(true);}
        });
    private static void initMirrorCursorOverlay(Class<?> scCls,Class<?> bCls){CURSOR_RENDERER.init(scCls,bCls,POINTER.x(),POINTER.y());}
    private static void updateMirrorCursorSurface(float x,float y,boolean pressing,boolean show){CURSOR_RENDERER.render(x,y,pressing,show);}
    private static void startMirrorCursorPoller(){stopMirrorCursorPoller();CURSOR_POLLER.start();}
    private static void stopMirrorCursorPoller(){CURSOR_POLLER.stop();CURSOR_RENDERER.cancelHide();boolean was=POINTER.stopCapture();
        if(was)notifyMirrorEdgeCapture(false,POINTER.x(),POINTER.y());CURSOR_RENDERER.clearVisibility();}

    private static final com.extbridge.daemon.repo.manager.AndroidDisplayWindowPolicy WINDOW_POLICY=
        new com.extbridge.daemon.repo.manager.AndroidDisplayWindowPolicy(()->sCtx,()->SkyBridgeDaemon.ANDROID_SERVICES.wm(),SkyBridgeDaemon::runCmdOut);
    private static void restoreGlobalFullscreenPrefs(){WINDOW_POLICY.restoreGlobalFullscreenPrefs();}
    private static void applyDisplayFullscreenPolicy(int id,boolean enable){WINDOW_POLICY.applyDisplayFullscreenPolicy(id,enable);}
    private static void applyDisplayLocalImePolicy(int id){WINDOW_POLICY.applyDisplayLocalImePolicy(id);}
    private static final com.extbridge.daemon.repo.manager.AndroidAppCompatLaunchRepository APP_RELAUNCH=
        new com.extbridge.daemon.repo.manager.AndroidAppCompatLaunchRepository(()->sCtx,()->SkyBridgeDaemon.ANDROID_SERVICES.atm(),()->SkyBridgeDaemon.ANDROID_SERVICES.mStartActivity(),SkyBridgeDaemon::makeExtLaunchOptionsForMode);
    private static final com.extbridge.daemon.service.AppCompatService APP_COMPAT=
        com.extbridge.daemon.app.AppCompatGraph.create(new com.extbridge.daemon.repo.AppCompatRepository(){
            public com.extbridge.daemon.model.AppRuleSnapshot load(){SettingsDomain.Rules rules=SETTINGS.loadRules();return new com.extbridge.daemon.model.AppRuleSnapshot(rules.entries,rules.rewrite);}
            public void save(Map<String,Integer> rules){SETTINGS.saveRules(rules);}
            public String shell(String... args){return runCmdOut(args);}
            public LaunchTarget prepare(String pkg){return APP_RELAUNCH.prepare(pkg);}
            public int desktopId(){return sVdId;}public int mirrorMode(){return sMirrorMode;}
            public void notifyHelper(){notifyHelperSync();}
        });
    private static void loadAppModes(){APP_COMPAT.load();}
    private static int getAppMode(String pkg){return APP_COMPAT.mode(pkg);}
    private static boolean shouldCompatOverridePkg(String pkg){return com.extbridge.daemon.service.AppCompatService.allowedPackage(pkg);}
    private static void applyAppModeCompat(String pkg,int mode,boolean force){APP_COMPAT.apply(pkg,mode,force);}
    private static void resetAppFullscreenCompatAll(){APP_COMPAT.restoreOwned();}

    private static final com.extbridge.daemon.repo.manager.AndroidDisplayModeControls MODE_PLATFORM=
        new com.extbridge.daemon.repo.manager.AndroidDisplayModeControls(()->sDm,SkyBridgeDaemon::findExternalDisplay,SkyBridgeDaemon::runCmdOut,(obj,key)->readIntField(obj,key,0));
    private static final com.extbridge.daemon.service.ProjectionConfigService CONFIG=
        com.extbridge.daemon.app.ProjectionConfigGraph.create(new com.extbridge.daemon.repo.ProjectionConfigRepository(){
            public com.extbridge.daemon.model.ProjectionConfigRecord load(com.extbridge.daemon.model.ProjectionConfigRecord d){
                SettingsDomain.Config c=SETTINGS.load(new SettingsDomain.Config(d.width,d.height,d.dpi,d.fps,d.fullscreen,d.rotation,d.sideMode,d.explicit));
                return c==null?null:new com.extbridge.daemon.model.ProjectionConfigRecord(c.w,c.h,c.dpi,c.fps,c.fullscreen,c.rotation,c.sideMode,c.hasUserConf);
            }
            public void save(com.extbridge.daemon.model.ProjectionConfigRecord d){SETTINGS.save(new SettingsDomain.Config(d.width,d.height,d.dpi,d.fps,d.fullscreen,d.rotation,d.sideMode,d.explicit));}
            public int fullscreenPolicy(){return sFullscreenPolicy;}public int sideMode(){return sMirrorSideMode;}
            public void loadPolicy(int fullscreen,int side){sFullscreenPolicy=fullscreen;sMirrorSideMode=side;}
            public java.util.List<ReportedMode> reportedModes(){return MODE_PLATFORM.modes();}
            public com.extbridge.daemon.model.NativeModeFacts currentMode(){return MODE_PLATFORM.currentMode();}
            public int selectedId(){return MODE_PLATFORM.selectedId();}public int activeId(){return sExtId;}public int mirrorMode(){return sMirrorMode;}
            public boolean schedulerAvailable(){return sHandler!=null;}
            public void sleep(long ms){SystemClock.sleep(ms);}
            public void post(Runnable r,long delay){postForLease(()->{synchronized(sDisplayLock){r.run();}},delay);}
            public void resizeOrRebuild(){liveResizeOrRebuild();}
            public void requestMirrorRebuild(){sForceRebuild=true;sSideVdAttempted=false;tick();}
            public void transform(){applySurfaceTransform();}
            public void reassert(){SkyBridgeDaemon.reassert();}
            public void notifyHelper(){notifyHelperSync();}
        });
    private static Point readDisplay0RealSize(){return MODE_PLATFORM.readDisplay0Size();}
    private static void loadConf(){if(!CONFIG.load())return;sMirrorMode=0;if(CONFIG.explicit())POINTER.center(CONFIG.virtualWidth()*.5f,CONFIG.virtualHeight()*.5f);loadAppModes();}
    private static void saveConf(){CONFIG.save();}
    private static boolean applyConfig(int w,int h,int dpi,int fps,int mode,int rot){synchronized(sDisplayLock){return CONFIG.apply(w,h,dpi,fps,mode,rot);}}
    private static void syncPhysicalModeIfChanged(){synchronized(sDisplayLock){CONFIG.syncPhysical();}}
    private static int setRotation(int req){synchronized(sDisplayLock){return CONFIG.rotate(req);}}

    private static final com.extbridge.daemon.repo.manager.AndroidDaemonServices ANDROID_SERVICES=new com.extbridge.daemon.repo.manager.AndroidDaemonServices();
    private static final com.extbridge.daemon.repo.manager.AndroidDaemonControlServer CONTROL_SERVER=
        new com.extbridge.daemon.repo.manager.AndroidDaemonControlServer(SkyBridgeDaemon::isTrustedDaemonServerUid,SkyBridgeDaemon::isTrustedCaller,
            ()->sShuttingDown,()->{sShuttingDown=true;cleanupDisplay(true);},()->enqueuePushBinderToHelper(false));
    private static final com.extbridge.daemon.repo.manager.AndroidDaemonPeerChannel PEER=
        com.extbridge.daemon.app.DaemonPeerGraph.create(HELPER_TRANSPORT,()->sCtx,()->sCtlBinder,()->sShuttingDown,
            SkyBridgeDaemon::getVerifiedHelperUid,SkyBridgeDaemon::isTrustedCaller,SkyBridgeDaemon::releaseStaleMouseDragOnHelperDeath,sBinderPushExec,sBgIoExec);
    private static IBinder createDaemonBinder(){
        return new com.extbridge.daemon.controller.DaemonBinderEntry(SkyBridgeDaemon::isTrustedCaller,
            new com.extbridge.daemon.controller.DaemonBinderEntry.Route(){
                public boolean handles(int c){return c>=100&&c<=102;}
                public boolean transact(int c,Parcel d,Parcel r)throws RemoteException{synchronized(sDisplayLock){return !sShuttingDown&&displayWire!=null&&displayWire.transact(c,d,r);}}
            },
            new com.extbridge.daemon.controller.DaemonBinderEntry.Route(){public boolean handles(int c){return legacyInputWire.handles(c);}public boolean transact(int c,Parcel d,Parcel r)throws RemoteException{return legacyInputWire.transact(c,d,r);}},
            new com.extbridge.daemon.controller.DaemonBinderEntry.Route(){public boolean handles(int c){return legacyOutputWire.handles(c);}public boolean transact(int c,Parcel d,Parcel r)throws RemoteException{return legacyOutputWire.transact(c,d,r);}},
            new com.extbridge.daemon.controller.DaemonBinderEntry.Route(){public boolean handles(int c){return legacyTaskWire.handles(c);}public boolean transact(int c,Parcel d,Parcel r)throws RemoteException{return legacyTaskWire.transact(c,d,r);}},
            new com.extbridge.daemon.controller.DaemonBinderEntry.Route(){public boolean handles(int c){return legacySystemWire.handles(c);}public boolean transact(int c,Parcel d,Parcel r)throws RemoteException{return legacySystemWire.transact(c,d,r);}},
            new com.extbridge.daemon.controller.DaemonBinderEntry.Route(){public boolean handles(int c){return legacyGraphicsWire.handles(c);}public boolean transact(int c,Parcel d,Parcel r)throws RemoteException{return legacyGraphicsWire.transact(c,d,r);}});
    }
    private static void enqueuePushBinderToHelper(boolean force){PEER.enqueue(force);}
    private static void notifyHelperSync(){PEER.notifySync();}
    private static void notifyMirrorEdgeCapture(boolean enter,float x,float y){PEER.notifyEdge(enter,x,y);}

    private static final com.extbridge.daemon.service.TaskActionService TASK_ACTIONS=
        com.extbridge.daemon.app.TaskActionGraph.create(new com.extbridge.daemon.repo.TaskActionRuntimeRepository(){
            public int desktopId(){return sVdId;}public int sideId(){return sSideVdId;}public int externalId(){return sExtId;}
            public int mirrorMode(){return sMirrorMode;}public int inputMode(){return INPUT_ROUTING.mode();}
            public boolean suspended(){return legacySuspended;}public boolean schedulerAvailable(){return sHandler!=null;}
            public boolean fullscreenPolicy(){return sFullscreenPolicy==1;}public long uptime(){return SystemClock.uptimeMillis();}
            public boolean allowedLaunch(String pkg,String cls){return TASK_AUTHORITY.allowedLaunch(pkg,cls);}
            public boolean allowedTask(int id,String pkg,boolean protect){return TASK_AUTHORITY.allowedTask(id,pkg,protect);}
            public int findTask(String pkg){return TASK_AUTHORITY.findTaskId(pkg);}public int launcherTask(){return SPLIT.launcherTask();}
            public int mode(String pkg){return APP_COMPAT.mode(pkg);}public int windowMode(int id){return TASK_WINDOW.mode(id);}
            public void applyCompat(String pkg,int mode,boolean force){APP_COMPAT.apply(pkg,mode,force);}
            public void clearDeprecatedFreeform(String pkg){APP_COMPAT.clearFreeform(pkg);}
            public boolean splitActive(){return SPLIT.active();}public com.extbridge.daemon.model.SplitDesktopState splitState(){return SPLIT.state();}
            public long lastSplitAction(){return SPLIT.lastAction();}
            public int routeLaunch(String pkg,String cls,boolean launcher){return SPLIT.routeLaunch(pkg,cls,launcher);}
            public boolean routeSwitch(int id,String pkg){return SPLIT.routeSwitch(id,pkg);}
            public void exitSplit(boolean focus){SPLIT.exit(focus);}public void detachSplit(String pkg,int id){SPLIT.detach(pkg,id);}
            public void fullscreen(int id,boolean sync){detachFreeformAndEnsureFullscreen(id,sync);}
            public boolean removeRaw(int id){return TASK_WINDOW.remove(id);}
            public void postLease(Runnable r,long delay){postForLease(r,delay);}
            public void postFocus(Runnable r,long delay){if(sHandler!=null)sHandler.postDelayed(r,delay);}
            public void focus(int id){focusDisplayForKey(id);}public void reassertDisplay0(){reassertDisplay0FocusForMirrorCapture();}
            public void notifyHelper(){notifyHelperSync();}public String shell(String... args){return runCmdOut(args);}
        },()->sCtx,()->ANDROID_SERVICES.atm(),()->ANDROID_SERVICES.mStartActivity());
    private static boolean isHelperTopOnDisplay0(){return TASK_ACTIONS.helperTopDisplay0();}
    private static void rescueStrayTasksOnSideVd(int id){TASK_ACTIONS.rescue(id);}
    private static boolean launchComponentOnVd(String pkg,String cls){return TASK_ACTIONS.launch(pkg,cls);}
    private static ActivityOptions makeExtLaunchOptionsForMode(int id,int mode){return com.extbridge.daemon.repo.manager.AndroidTaskActionPlatform.options(id,mode);}
    private static boolean switchToTaskOnVd(int id,String pkg){return TASK_ACTIONS.switchTask(id,pkg);}
    private static int setTaskLiveWindowMode(int id,String pkg,int mode){return TASK_ACTIONS.liveMode(id,pkg,mode);}
    private static boolean removeTaskById(int id){return TASK_ACTIONS.remove(id);}
    private static boolean minimizeToExtHome(int id,String pkg){return TASK_ACTIONS.minimize(id,pkg);}
    private static ArrayList<Integer> collectExtUserTaskIds(int id){return TASK_ACTIONS.collect(id);}
    private static void enforceRunningExtTasksFullscreen(boolean apply){TASK_ACTIONS.enforce(apply);}
    private static void sanitizeSystemHomeTasks(boolean startup){TASK_ACTIONS.sanitize(startup);}
    private static void scheduleHomeSanitize(){
        long gen=resourceGeneration;
        sBgIoExec.execute(()->{synchronized(sDisplayLock){if(gen==resourceGeneration&&!legacySuspended&&sExtId>0)sanitizeSystemHomeTasks(false);}});
    }

    private static final com.extbridge.daemon.repo.manager.AndroidInputFocusRepository INPUT_FOCUS=
        new com.extbridge.daemon.repo.manager.AndroidInputFocusRepository(()->ANDROID_SERVICES.atm(),()->ANDROID_SERVICES.wm(),()->ANDROID_SERVICES.mFocusTopTask(),()->ANDROID_SERVICES.mMoveDisplayToTop());
    private static final com.extbridge.daemon.repo.manager.AndroidKeyboardEvents KEY_EVENTS=
        new com.extbridge.daemon.repo.manager.AndroidKeyboardEvents(INPUT_EVENTS);
    private static final com.extbridge.daemon.service.KeyboardService KEYBOARD=
        com.extbridge.daemon.app.KeyboardGraph.create(new com.extbridge.daemon.repo.KeyboardRuntimeRepository(){
            public boolean validExternal(){return sExtId>0&&legacyProjectionAccepted&&!legacySuspended&&findExternalDisplay()!=null;}
            public boolean injectionAvailable(){return ANDROID_SERVICES.iIm()!=null&&ANDROID_SERVICES.mInjectInput()!=null;}
            public int mirrorMode(){return sMirrorMode;}public int desktopId(){return sVdId;}
            public boolean helperTopDefault(){return TASK_ACTIONS.helperTopDisplay0();}
            public void focus(int id){INPUT_FOCUS.focus(id);}
            public com.extbridge.daemon.model.InjectionOutcome keyPair(int id,int code,int meta){return KEY_EVENTS.keyPair(id,code,meta);}
            public void ascii(int id,String text){KEY_EVENTS.ascii(id,text);}
            public void backFallback(int id){runCmdOut("cmd","input","-d",String.valueOf(id),"keyevent","4");}
        });
    private static void focusDisplayForKey(int display){INPUT_FOCUS.focus(display);}
    private static void reassertDisplay0FocusForMirrorCapture(){if(sMirrorMode==1&&POINTER.captured())INPUT_FOCUS.reassertDefault();}
}
