package com.extbridge.daemon.app;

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

public final class DaemonApplication implements Runnable {
    private static final com.extbridge.common.repo.manager.OwnedDisplays OWNED = new com.extbridge.common.repo.manager.OwnedDisplays();
    private static final com.extbridge.common.repo.manager.VirtualDisplayResources VIRTUALS = new com.extbridge.common.repo.manager.VirtualDisplayResources(OWNED);
    private static final com.extbridge.daemon.repo.manager.AndroidProjectionResources OUTPUT_RESOURCES = new com.extbridge.daemon.repo.manager.AndroidProjectionResources(VIRTUALS);
    private static com.extbridge.common.service.DisplaySessionService displaySession;
    private static com.extbridge.daemon.controller.DisplayEvents displayEvents;
    private static com.extbridge.daemon.controller.DisplayWireController displayWire;
    private static final long DISPLAY_EPOCH = new java.security.SecureRandom().nextLong();

    private static final String EXPECTED_HELPER_CERT_SHA256 = com.extbridge.common.protocol.ForkIdentity.CERT_SHA256;
    private static final String CONF_PATH = "/data/local/tmp/extbridge_sky0458.conf";
    private static final String APP_CONF_PATH = "/data/local/tmp/extbridge_sky0458_apps.conf";
    private static final SettingsService SETTINGS = SettingsGraph.create(CONF_PATH, APP_CONF_PATH);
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

    private static final int EDGE_MARGIN_MIN_PX = 48;


    private static final com.extbridge.daemon.service.InputStatusService INPUT_STATUS=com.extbridge.daemon.app.InputStatusGraph.create();
    private static volatile boolean sShuttingDown = false;
    private static volatile boolean sCleanupDoneOnShutdown = false;

    private static final int SPLIT_GAP_PX = 8;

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
                    public int activeId(){return DaemonApplication.LIFECYCLE.extId();}
                    public boolean suspended(){return DaemonApplication.LIFECYCLE.suspended();}
                    public int[] ownedIds(){return OWNED.ids();}
                    public boolean selectionAllowed(){return !hasUpstreamVirtualDisplay();}
                    public void requestSelectedLegacy(){LIFECYCLE.requestLegacy();sHandler.post(()->{try{tick();}catch(Throwable ignored){}});}
                    public void suspendLegacy(){LIFECYCLE.suspendLegacy();}
                });
            displaySession=graph.session;
            displayWire=graph.wire;
            displayEvents = new com.extbridge.daemon.controller.DisplayEvents(sDm, displaySession,
                id -> {
                    synchronized (sDisplayLock) {
                        OWNED.removed(id);
                        LIFECYCLE.removed(id);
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

            System.out.println("EXTBRIDGE_V3_DAEMON_STARTED cfg=" + DaemonApplication.CONFIG.virtualWidth() + "x" + DaemonApplication.CONFIG.virtualHeight() + "@" + DaemonApplication.CONFIG.dpi() + "dpi," + DaemonApplication.CONFIG.virtualFps() + "fps");
            System.out.flush();

            sBgIoExec.execute(() -> {
                HELPER_TRANSPORT.configureVerifiedAppOps(DaemonApplication::runCmdOut);
                grantAppWidgetBind();
                // Only a selected legacy output may trigger display/task sanitization.
                synchronized(sDisplayLock){if(DaemonApplication.LIFECYCLE.extId()>0&&!DaemonApplication.LIFECYCLE.suspended())sanitizeSystemHomeTasks(true);}
            });
            sHandler.post(new DaemonApplication());
            Looper.loop();
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void initSurfaceReflection(){AndroidSurfaceTransactions.initSurfaceReflection();}

    private static boolean isValidPackageName(String pkg) { return com.extbridge.daemon.service.TaskAuthorityService.validPackage(pkg); }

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

    private static boolean isHelperProcessRunning(){return HELPER_TRANSPORT.isHelperProcessRunning();}

    // Existing platform resources stay behind a narrow mode lifecycle port.
    private static final com.extbridge.daemon.service.LegacyProjectionService legacyProjection =
            com.extbridge.daemon.app.LegacyProjectionGraph.create(new com.extbridge.daemon.repo.LegacyProjectionRepository(){
                public boolean mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode()==1;}
                public boolean desktopPresent(){return OUTPUT_RESOURCES.getVd()!=null;}
                public boolean mirrorPresent(){return OUTPUT_RESOURCES.getMir0Sc()!=null;}
                public boolean sidePresent(){return OUTPUT_RESOURCES.getSideVd()!=null;}
                public boolean rootPresent(){return OUTPUT_RESOURCES.getRootSc()!=null;}
                public boolean stockFallback(){return "NATIVE_MIRROR_STOCK".equals(DaemonApplication.LIFECYCLE.render());}
                public boolean forceRebuild(){return DaemonApplication.LIFECYCLE.forceRebuild();}
                public void clearForceRebuild(){LIFECYCLE.clearForce();}
                public void clearSideAttempt(){LIFECYCLE.clearSideAttempt();}
                public int sideMode(){return DaemonApplication.LIFECYCLE.sideMode();}
                public boolean sideAttempted(){return DaemonApplication.LIFECYCLE.sideAttempted();}
                public int lastSideAttemptMode(){return DaemonApplication.LIFECYCLE.lastSideAttempt();}
                public int externalId(){return DaemonApplication.LIFECYCLE.extId();}
                public int sideId(){return DaemonApplication.LIFECYCLE.sideId();}
                public int lastPushedId(){return DaemonApplication.LIFECYCLE.lastPushedId();}
                public void markPushedId(int id){LIFECYCLE.markPushed(id);}
                public boolean helperBinderAlive(){return PEER.alive();}
                public void cleanup(){cleanupDisplay(false);}
                public void attachMirror(int id){attachMirrorDisplay(id);}
                public void attachDesktop(int id){attachDisplay(id);}
                public boolean updateMirrorGeometry(){return DaemonApplication.updateMirrorGeometry(true);}
                public boolean reassert(){return DaemonApplication.reassert();}
                public void failAttach(String reason){failedLegacyAttach(reason);}
                public void rescueSideTasks(int svd){
                    final long lease=DaemonApplication.LIFECYCLE.generation();
                    sBgIoExec.execute(()->{
                        synchronized(sDisplayLock){
                            if(lease==DaemonApplication.LIFECYCLE.generation()&&!DaemonApplication.LIFECYCLE.suspended())rescueStrayTasksOnSideVd(svd);
                        }
                    });
                }
                public void applySurfaceTransform(){DaemonApplication.applySurfaceTransform();}
                public void notifyHelper(){notifyHelperSync();}
                public void pushBinder(){enqueuePushBinderToHelper(true);}
                public void checkInput(){DaemonApplication.checkInput();}
                public void enforceRunningTasks(){enforceRunningExtTasksFullscreen(DaemonApplication.LIFECYCLE.fullscreenPolicy()==1);}
            });

    private static final com.extbridge.daemon.service.LegacyRestoreService legacyRestore =
            com.extbridge.daemon.app.LegacyRestoreGraph.create(new com.extbridge.daemon.repo.LegacyRestoreRepository(){
                public boolean shuttingDown(){return sShuttingDown;}
                public boolean cleanupDoneOnShutdown(){return sCleanupDoneOnShutdown;}
                public void markCleanupDoneOnShutdown(){sCleanupDoneOnShutdown=true;}
                public void invalidateProjection(){LIFECYCLE.invalidate();}
                public void unregisterMirrorListener(){unregisterMirrorDisplayListener();}
                public boolean externalUnplugged(){return findExternalDisplay()==null;}
                public void clearSideAttempt(){LIFECYCLE.clearSideAttempt();}
                public boolean brightnessRestorePending(){return SCREEN_DIM.restorePending();}
                public void restoreBrightness(){setMainScreenDim(0);}
                public boolean oldGestureTargetValid(){return LIFECYCLE.oldGestureValid(POINTER.dragDisplay());}
                public void releaseOldGesture(){releaseStaleMouseDragOnHelperDeath();}
                public void clearGestureLocally(){
                    POINTER.clearGesture();
                }
                public void stopMirrorCursor(){stopMirrorCursorPoller();}
                public void unbindInput(){DaemonApplication.unbindInput();}
                public int externalId(){return DaemonApplication.LIFECYCLE.extId();}
                public int desktopId(){return DaemonApplication.LIFECYCLE.desktopId();}
                public void unbindWindowManager(boolean unbindWm,int prevExtId){LIFECYCLE.unbind(unbindWm,prevExtId);}
                public void releaseVirtuals(){
                    OUTPUT_RESOURCES.releaseDesktop(DaemonApplication.LIFECYCLE.desktopId());
                    LIFECYCLE.clearCreated();
                    OUTPUT_RESOURCES.releaseSide(DaemonApplication.LIFECYCLE.sideId());
                }
                public void releaseQueues(){OUTPUT_RESOURCES.releaseQueues();}
                public void releaseSurfaces(){OUTPUT_RESOURCES.releaseSurfaces();}
                public void releaseLayers(){OUTPUT_RESOURCES.releaseLayers();}
                public void clearProjectionState(){LIFECYCLE.clearProjectionState();}
                public boolean mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode()==1;}
                public boolean splitActive(){return SPLIT.active();}
                public void exitSplitAndRestore(){try{DaemonApplication.exitSplitAndRestore(false);}catch(Throwable ignored){}}
                public void clearSplitState(){SPLIT.clear();}
                public void restoreGlobalFullscreen(){restoreGlobalFullscreenPrefs();}
                public void resetAppCompat(){resetAppFullscreenCompatAll();}
            });

    private static void cleanupDisplay(boolean unbindWm) {
        synchronized (sDisplayLock) {
            legacyRestore.cleanup(unbindWm);
        }
    }

    private static final com.extbridge.daemon.repo.manager.AndroidInputEventRepository INPUT_EVENTS =
            com.extbridge.daemon.app.InputEventGraph.create(()->DaemonApplication.ANDROID_SERVICES.iIm(),()->DaemonApplication.ANDROID_SERVICES.mInjectInput(),()->DaemonApplication.ANDROID_SERVICES.mSetDisplayId(),INPUT_STATUS::record);

    private static void injectKey(int keyCode, int metaState) {
        long lease=DaemonApplication.LIFECYCLE.generation();
        synchronized(sDisplayLock) {
            if(!LIFECYCLE.inputAuthorized(lease)) {
                INPUT_STATUS.record(-2);
                return;
            }
            KEYBOARD.key(keyCode,metaState);
        }
    }

    private static void injectAscii(String text) {
        long lease=DaemonApplication.LIFECYCLE.generation();
        synchronized(sDisplayLock) {
            if(!LIFECYCLE.inputAuthorized(lease)) {
                INPUT_STATUS.record(-2);
                return;
            }
            KEYBOARD.ascii(text);
        }
    }

    private static void injectMouseAction(int type, float a1, float a2) {
        long lease=DaemonApplication.LIFECYCLE.generation();
        synchronized(sDisplayLock) {
            if(!LIFECYCLE.inputAuthorized(lease)) {
                INPUT_STATUS.record(-2);
                return;
            }
            POINTER.mouse(type,a1,a2);
        }
    }

    private static void postForLease(Runnable action,long delay) {
        Handler handler=sHandler;
        if(handler==null)return;
        long lease=DaemonApplication.LIFECYCLE.generation();
        handler.postDelayed(()->{
            synchronized(sDisplayLock) {
                if(LIFECYCLE.canRunLease(lease))action.run();
            }
        },delay);
    }

    private static void scheduleForLease(Runnable action,long delay) {
        long lease=DaemonApplication.LIFECYCLE.generation();
        sBgSchedExec.schedule(()->{
            synchronized(sDisplayLock) {
                if(LIFECYCLE.canRunLease(lease))action.run();
            }
        },delay,TimeUnit.MILLISECONDS);
    }

    private static void scheduleMirrorSideClickPostChecks() {
        if (sHandler == null || sShuttingDown) return;
        postForLease(DaemonApplication::reassertDisplay0FocusForMirrorCapture, 22L);
        postForLease(DaemonApplication::reassertDisplay0FocusForMirrorCapture, 85L);
        final int checkSideVdId = DaemonApplication.LIFECYCLE.sideId();
        if (checkSideVdId > 0) {
            scheduleForLease(() -> rescueStrayTasksOnSideVd(checkSideVdId), 35L);
            scheduleForLease(() -> rescueStrayTasksOnSideVd(checkSideVdId), 110L);
            scheduleForLease(() -> rescueStrayTasksOnSideVd(checkSideVdId), 280L);
        }
    }

    private static void handleSideDirectTouch(int action, float sx, float sy) {
        long lease=DaemonApplication.LIFECYCLE.generation();
        synchronized(sDisplayLock) {
            if(!LIFECYCLE.inputAuthorized(lease)) {
                INPUT_STATUS.record(-2);
                return;
            }
            POINTER.sideTouch(action,sx,sy);
        }
    }

    private static boolean handleCapturedMirrorMouse(int actionType, float a1, float a2, float a3) {
        long lease=DaemonApplication.LIFECYCLE.generation();
        synchronized(sDisplayLock) {
            if(!LIFECYCLE.inputAuthorized(lease)) {
                INPUT_STATUS.record(-2);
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
            new com.extbridge.daemon.repo.manager.AndroidHelperTransport(()->sCtx,DaemonApplication::getVerifiedHelperUid);

    private static Context fixShellContext(Context base){return com.extbridge.daemon.repo.manager.AndroidHelperTransport.fixShellContext(base);}

    private static String getModesSummary(){return CONFIG.modesSummary();}

    private static boolean isTrustedCaller(int callingUid){
        return com.extbridge.common.service.PeerTrustService.daemonCaller(callingUid,android.os.Process.myUid(),DaemonApplication::getVerifiedHelperUid);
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
                public int lastInjectionStatus(){return INPUT_STATUS.last();}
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
                    MirrorGeometry g = DaemonApplication.LIFECYCLE.geometry();
                    com.extbridge.daemon.model.LegacyOutputStatus st=new com.extbridge.daemon.model.LegacyOutputStatus();
                    st.extId=DaemonApplication.LIFECYCLE.extId();
                    st.vdId=DaemonApplication.LIFECYCLE.desktopId();
                    st.physW=DaemonApplication.CONFIG.physicalWidth();
                    st.physH=DaemonApplication.CONFIG.physicalHeight();
                    st.physFpsX100=Math.round(DaemonApplication.CONFIG.physicalFps() * 100f);
                    st.virtW=DaemonApplication.LIFECYCLE.mirrorMode() == 1 ? DaemonApplication.CONFIG.physicalWidth() : DaemonApplication.CONFIG.virtualWidth();
                    st.virtH=DaemonApplication.LIFECYCLE.mirrorMode() == 1 ? DaemonApplication.CONFIG.physicalHeight() : DaemonApplication.CONFIG.virtualHeight();
                    st.virtDpi=DaemonApplication.CONFIG.dpi();
                    st.virtFpsX100=Math.round(DaemonApplication.CONFIG.virtualFps() * 100f);
                    st.inputMode=INPUT_ROUTING.mode();
                    st.cursorX=cx;
                    st.cursorY=cy;
                    st.lastInputCount=INPUT_ROUTING.count();
                    st.modesSummary=getModesSummary();
                    st.renderMode=DaemonApplication.LIFECYCLE.render();
                    st.mirrorMode=DaemonApplication.LIFECYCLE.mirrorMode();
                    st.fullscreenPolicy=DaemonApplication.LIFECYCLE.fullscreenPolicy();
                    st.rotation=DaemonApplication.CONFIG.rotation();
                    st.lastInjectStatus=INPUT_STATUS.last();
                    st.splitActive=splitAct;
                    st.splitRatioPct=splitRatioPct;
                    st.slot0=s0;
                    st.slot1=s1;
                    st.sideMode=DaemonApplication.LIFECYCLE.sideMode();
                    st.sideId=DaemonApplication.LIFECYCLE.sideId();
                    st.d0W=g.d0W;
                    st.d0H=g.d0H;
                    st.mirX=g.mirX;
                    st.mirY=g.mirY;
                    st.mirW=g.mirW;
                    st.mirH=g.mirH;
                    return st;
                }
                public boolean applyConfig(int w,int h,int dpi,int fpsX100,int phys,int rotation){return DaemonApplication.applyConfig(w,h,dpi,fpsX100,phys,rotation);}
                public int lastPhysicalResult(){return DaemonApplication.CONFIG.lastPhysicalResult();}
                public int physicalWidth(){return DaemonApplication.CONFIG.physicalWidth();}
                public int physicalHeight(){return DaemonApplication.CONFIG.physicalHeight();}
                public int physicalFpsX100(){return Math.round(DaemonApplication.CONFIG.physicalFps()*100f);}
                public void rebuild(){LIFECYCLE.rebuild();}
                public void setMirrorMode(int req){LIFECYCLE.setMirror(req);}
                public int mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode();}
                public void setFullscreenPolicy(int req){LIFECYCLE.setFullscreen(req);}
                public int fullscreenPolicy(){return DaemonApplication.LIFECYCLE.fullscreenPolicy();}
                public int setRotation(int req){return DaemonApplication.setRotation(req);}
                public void setSideMode(int req){LIFECYCLE.setSide(req);}
                public int sideMode(){return DaemonApplication.LIFECYCLE.sideMode();}
                public void beginShutdown(){sShuttingDown=true;cleanupDisplay(true);}
                public void scheduleExit(){new Thread(()->{SystemClock.sleep(80);System.exit(0);}).start();}
            });

    private static final com.extbridge.daemon.service.TaskAuthorityService TASK_AUTHORITY=
        com.extbridge.daemon.app.TaskAuthorityGraph.create(()->sCtx,()->DaemonApplication.ANDROID_SERVICES.atm(),DaemonApplication::getVerifiedHelperUid,()->DaemonApplication.LIFECYCLE.desktopId());
    private static final com.extbridge.daemon.controller.LegacyTaskWireController legacyTaskWire =
            com.extbridge.daemon.app.LegacyTaskCommandGraph.create(new com.extbridge.daemon.repo.LegacyTaskCommands(){
                public boolean useHalfPicker(){return SPLIT.halfPicker();}
                public void launchLauncher(){DaemonApplication.launchLauncher();}
                public boolean launchComponent(String pkg,String cls){return launchComponentOnVd(pkg,cls);}
                public java.util.List<com.extbridge.daemon.model.TaskFacts.Row> tasks(){return listLegacyTasks();}
                public boolean switchToTask(int tid,String pkg){return switchToTaskOnVd(tid,pkg);}
                public boolean removeTask(int tid){return removeTaskById(tid);}
                public int appMode(String pkg){return getAppMode(pkg);}
                public boolean mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode()==1;}
                public void applyAppModeCompat(String pkg,int mode){DaemonApplication.applyAppModeCompat(pkg,mode,false);}
                public Map<String,Integer> appModes(){return APP_COMPAT.modes();}
                public boolean setAppMode(String pkg,int mode,int restart){return APP_COMPAT.set(pkg,mode,restart);}
                public void resetAppModes(){APP_COMPAT.resetAll();}
                public boolean splitAction(int action,int arg,String pkg,String cls){return handleSplitAction(action,arg,pkg,cls);}
                public com.extbridge.daemon.model.LegacySplitStatus splitStatus(){
                    MirrorGeometry g=DaemonApplication.LIFECYCLE.geometry();
                    com.extbridge.daemon.model.LegacySplitStatus st=new com.extbridge.daemon.model.LegacySplitStatus();
                    com.extbridge.daemon.model.SplitDesktopState split=SPLIT.state();
                    st.active=split.active?1:0;st.ratioPct=Math.round(split.ratio*100f);st.slot0=split.slot0;st.slot1=split.slot1;
                    st.sideMode=DaemonApplication.LIFECYCLE.sideMode();
                    st.sideId=DaemonApplication.LIFECYCLE.sideId();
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
                        public boolean isValidPackageName(String pkg){return DaemonApplication.isValidPackageName(pkg);}
                        public int findTaskIdForPkg(String pkg){return DaemonApplication.findTaskIdForPkg(pkg);}
                        public boolean isTaskAllowedForExtControl(int tid,String pkg,boolean block){return DaemonApplication.isTaskAllowedForExtControl(tid,pkg,block);}
                        public Rect getTaskBounds(int tid){return DaemonApplication.getTaskBounds(tid);}
                        public Object invokeTaskSnapshotRaw(int tid,boolean live){return DaemonApplication.invokeTaskSnapshotRaw(tid,live);}
                        public byte[] getWallpaperBytes(boolean force){return DaemonApplication.getWallpaperBytes(force);}
                    }));

    private static boolean isProtectedSystemTaskPkg(String pkg) { return com.extbridge.daemon.service.TaskAuthorityService.protectedTask(pkg); }

    private static boolean isTaskAllowedForExtControl(int taskId, String expectedPkg, boolean blockDisplay0Settings) { return TASK_AUTHORITY.allowedTask(taskId,expectedPkg,blockDisplay0Settings); }

    private static final com.extbridge.daemon.repo.manager.AndroidWallpaperRepository WALLPAPER =
            new com.extbridge.daemon.repo.manager.AndroidWallpaperRepository(()->sCtx);
    private static byte[] getWallpaperBytes(boolean force){return WALLPAPER.getWallpaperBytes(force);}

    private static int readIntField(Object obj, String name, int def) {
        return com.extbridge.daemon.repo.manager.TaskReflection.readIntField(obj,name,def);
    }

    private static java.util.List<com.extbridge.daemon.model.TaskFacts.Row> listLegacyTasks() {
        com.extbridge.daemon.service.TaskListService tasks=com.extbridge.daemon.app.TaskListGraph.create(DaemonApplication.ANDROID_SERVICES.atm());
        Map<String,Integer> modes=APP_COMPAT.modes();
        com.extbridge.daemon.model.SplitDesktopState split=SPLIT.state();
        java.util.List<com.extbridge.daemon.model.TaskFacts.Row> rows=tasks.list(DaemonApplication.LIFECYCLE.desktopId(),split.active,split.slot0,split.slot1,modes);
        return rows;
    }

    private static float clampSplitRatio(float r) {
        return DisplaySettings.splitRatio(r);
    }

    private static Rect calcSplitRect(int slot, float ratio) {
        int[] r = DisplaySettings.splitRect(DaemonApplication.CONFIG.virtualWidth(),DaemonApplication.CONFIG.virtualHeight(),SPLIT_GAP_PX,slot,ratio);
        return new Rect(r[0],r[1],r[2],r[3]);
    }

    private static int findTaskIdForPkg(String pkg) { return TASK_AUTHORITY.findTaskId(pkg); }

    private static String runCmdOut(String... cmd) {
        return com.extbridge.daemon.repo.manager.ShellCommandRunner.run(cmd);
    }

    private static final com.extbridge.daemon.service.ScreenDimService SCREEN_DIM=
        com.extbridge.daemon.app.ScreenDimGraph.create(DIM_BACKUP_PATH,()->sCtx,()->sDm,
            ()->!DaemonApplication.LIFECYCLE.suspended()&&DaemonApplication.LIFECYCLE.accepted()&&DaemonApplication.LIFECYCLE.extId()>0&&findExternalDisplay()!=null,
            DaemonApplication::restoreDimFocus,DaemonApplication::runCmdOut);
    private static void restoreDimFocus(){
                    if (DaemonApplication.LIFECYCLE.mirrorMode() == 0 && DaemonApplication.LIFECYCLE.desktopId() > 0 && INPUT_ROUTING.mode() != 0) {
                        final int targetVd = DaemonApplication.LIFECYCLE.desktopId();
                        if (sHandler != null) {
                            postForLease(() -> {
                                if (DaemonApplication.LIFECYCLE.mirrorMode() == 0 && DaemonApplication.LIFECYCLE.desktopId() == targetVd && INPUT_ROUTING.mode() != 0) {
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
        com.extbridge.daemon.app.SystemRuntimeGraph.create(()->sCtx,()->DaemonApplication.ANDROID_SERVICES.atm(),()->DaemonApplication.ANDROID_SERVICES.mStartActivity(),()->DaemonApplication.LIFECYCLE.desktopId(),
            DaemonApplication::getVerifiedHelperUid,SCREEN_DIM::dimmed,DaemonApplication::setMainScreenDim,DaemonApplication::runCmdOut);
    private static final com.extbridge.daemon.service.MirrorTelemetryService MIRROR_TELEMETRY=
        com.extbridge.daemon.app.MirrorTelemetryGraph.create(()->sCtx,SYSTEM_RUNTIME::bluetoothName,DaemonApplication::runCmdOut);
    private static com.extbridge.daemon.model.LegacySystemStatus readLegacySystemStatus(){return SYSTEM_RUNTIME.status();}
    private static boolean execSysAction(int act,int arg,String str){return SYSTEM_RUNTIME.action(act,arg,str);}
    private static boolean grantAppWidgetBind(){return SYSTEM_RUNTIME.grantWidget();}
    private static com.extbridge.daemon.model.LegacyTelemetryStatus readLegacyTelemetryStatus(){return MIRROR_TELEMETRY.status();}

    private static final com.extbridge.daemon.service.TaskWindowService TASK_WINDOW=
        com.extbridge.daemon.app.TaskWindowGraph.create(()->DaemonApplication.ANDROID_SERVICES.atm(),()->DaemonApplication.LIFECYCLE.desktopId(),DaemonApplication::runCmdOut);
    private static final com.extbridge.daemon.repo.manager.AndroidTaskSnapshotRepository TASK_SNAPSHOT=
        new com.extbridge.daemon.repo.manager.AndroidTaskSnapshotRepository(()->DaemonApplication.ANDROID_SERVICES.atm());
    private static com.extbridge.daemon.model.TaskRect toTaskRect(Rect r){
        return r==null?null:new com.extbridge.daemon.model.TaskRect(r.left,r.top,r.right,r.bottom);
    }

    private static Rect getTaskBounds(int id){
        com.extbridge.daemon.model.TaskRect r=TASK_WINDOW.bounds(id);
        return r==null?null:new Rect(r.left,r.top,r.right,r.bottom);
    }

    private static void detachFreeformAndEnsureFullscreen(int id,boolean sync){TASK_WINDOW.detachFullscreen(id,sync,DaemonApplication.CONFIG.virtualWidth(),DaemonApplication.CONFIG.virtualHeight());}
    private static void ensureTaskResizeableAndMultiWindow(int id,Rect r){ensureTaskResizeableAndMultiWindow(id,r,false);}
    private static void ensureTaskResizeableAndMultiWindow(int id,Rect r,boolean force){TASK_WINDOW.multiWindow(id,toTaskRect(r),force);}


    private static Object invokeTaskSnapshotRaw(int id,boolean live){return TASK_SNAPSHOT.snapshot(id,live);}

    private static final com.extbridge.daemon.service.SplitDesktopService SPLIT=
        com.extbridge.daemon.app.SplitDesktopGraph.create(()->sCtx,()->DaemonApplication.ANDROID_SERVICES.atm(),()->DaemonApplication.ANDROID_SERVICES.mStartActivity(),()->DaemonApplication.LIFECYCLE.desktopId(),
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
            public int width(){return DaemonApplication.CONFIG.virtualWidth();}public int height(){return DaemonApplication.CONFIG.virtualHeight();}
            public void compat(String pkg,int mode,boolean force){applyAppModeCompat(pkg,mode,force);}
            public void fullscreen(int id,boolean sync){detachFreeformAndEnsureFullscreen(id,sync);}
            public void multiWindow(int id,com.extbridge.daemon.model.TaskRect b,boolean force){TASK_WINDOW.multiWindow(id,b,force);}
            public boolean bringFront(int id,com.extbridge.daemon.model.TaskRect b){return TASK_WINDOW.bringSplitFront(id,b);}
            public void post(Runnable r,long delay){if(sHandler!=null)postForLease(r,delay);}
            public void notifyHelper(){notifyHelperSync();}
            public boolean switchTask(int id,String pkg){return switchToTaskOnVd(id,pkg);}
        });

    private static boolean handleSplitAction(int a,int arg,String pkg,String cls){return SPLIT.action(a,arg,pkg,cls);}

    private static void exitSplitAndRestore(boolean focus){SPLIT.exit(focus);}

    private static com.extbridge.daemon.model.PointerGeometry toPointerGeometry(MirrorGeometry g){
        return new com.extbridge.daemon.model.PointerGeometry(g.d0W,g.d0H,g.mirX,g.mirY,g.mirW,g.mirH);
    }
    private static final com.extbridge.daemon.service.PointerMotionService POINTER=
        com.extbridge.daemon.app.PointerMotionGraph.create(new com.extbridge.daemon.repo.PointerRuntimeRepository(){
            public boolean validExternal(){return DaemonApplication.LIFECYCLE.extId()>0&&DaemonApplication.LIFECYCLE.accepted()&&!DaemonApplication.LIFECYCLE.suspended()&&findExternalDisplay()!=null;}
            public boolean injectionAvailable(){return DaemonApplication.ANDROID_SERVICES.iIm()!=null&&DaemonApplication.ANDROID_SERVICES.mInjectInput()!=null;}
            public boolean schedulerAvailable(){return sHandler!=null;}
            public int mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode();}public int mirrorSideMode(){return DaemonApplication.LIFECYCLE.sideMode();}
            public int desktopId(){return DaemonApplication.LIFECYCLE.desktopId();}public int sideId(){return DaemonApplication.LIFECYCLE.sideId();}
            public int physicalW(){return DaemonApplication.CONFIG.physicalWidth();}public int physicalH(){return DaemonApplication.CONFIG.physicalHeight();}
            public int virtualW(){return DaemonApplication.CONFIG.virtualWidth();}public int virtualH(){return DaemonApplication.CONFIG.virtualHeight();}
            public com.extbridge.daemon.model.PointerGeometry geometry(){return toPointerGeometry(DaemonApplication.LIFECYCLE.geometry());}
            public boolean insideMain(float x,float y){return DaemonApplication.LIFECYCLE.geometry().inside(x,y);}
            public float[] map(boolean mirror,int target,float x,float y){
                MirrorGeometry g=DaemonApplication.LIFECYCLE.geometry();return mirror?new float[]{g.mapX(target,x,DaemonApplication.CONFIG.physicalWidth()),g.mapY(target,y,DaemonApplication.CONFIG.physicalHeight())}:new float[]{x,y};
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
        new com.extbridge.daemon.repo.manager.AndroidExternalInputDevices(()->sIm,()->DaemonApplication.ANDROID_SERVICES.mAddAssoc(),()->DaemonApplication.ANDROID_SERVICES.mRemAssoc());
    private static final com.extbridge.daemon.service.InputRoutingService INPUT_ROUTING=
        com.extbridge.daemon.app.InputRoutingGraph.create(new com.extbridge.daemon.repo.InputRoutingRepository(){
            public boolean available(){return EXTERNAL_INPUT_DEVICES.available();}
            public boolean addAvailable(){return EXTERNAL_INPUT_DEVICES.addAvailable();}
            public boolean removeAvailable(){return EXTERNAL_INPUT_DEVICES.removeAvailable();}
            public boolean validTarget(){return DaemonApplication.LIFECYCLE.extId()>=0&&DaemonApplication.LIFECYCLE.accepted()&&!DaemonApplication.LIFECYCLE.suspended()&&findExternalDisplay()!=null;}
            public String uniqueId(){return DaemonApplication.LIFECYCLE.unique();}
            public void visitDevices(java.util.function.Consumer<com.extbridge.daemon.model.ExternalInputDevice> visitor){EXTERNAL_INPUT_DEVICES.visitDevices(visitor);}
            public boolean cursorDevicePresent(){return EXTERNAL_INPUT_DEVICES.cursorDevicePresent();}
            public boolean bind(String descriptor,String id){return EXTERNAL_INPUT_DEVICES.bind(descriptor,id);}
            public boolean unbind(String descriptor){return EXTERNAL_INPUT_DEVICES.unbind(descriptor);}
            public int mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode();}public int desktopId(){return DaemonApplication.LIFECYCLE.desktopId();}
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
            POINTER::gestureActive,()->DaemonApplication.LIFECYCLE.mirrorMode(),()->DaemonApplication.CONFIG.physicalWidth(),()->DaemonApplication.CONFIG.physicalHeight(),POINTER::position);
    private static final com.extbridge.daemon.repo.manager.AndroidMirrorCursorPoller CURSOR_POLLER=
        com.extbridge.daemon.app.MirrorCursorGraph.poller(()->sHandler,()->DaemonApplication.ANDROID_SERVICES.mGetCursorPos(),()->DaemonApplication.ANDROID_SERVICES.iIm(),
        new com.extbridge.daemon.repo.MirrorCursorPollCallbacks(){
            public boolean shuttingDown(){return sShuttingDown;}
            public boolean mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode()==1;}
            public boolean hasCursorSurface(){return OUTPUT_RESOURCES.getMirCursorSc()!=null;}
            public boolean captured(){return POINTER.captured();}
            public boolean physicalCursorPresent(){return hasExternalCursorDevice();}
            public com.extbridge.daemon.model.MirrorPollFacts geometry(){
                MirrorGeometry g=DaemonApplication.LIFECYCLE.geometry();return new com.extbridge.daemon.model.MirrorPollFacts(g.d0W,g.d0H,g.mirX,g.mirY,g.mirW,g.mirH);
            }
            public void resetSample(){POINTER.resetPoll();}
            public boolean sample(float x,float y,long now,com.extbridge.daemon.model.MirrorPollFacts g){
                return POINTER.pollSample(x,y,now,new com.extbridge.daemon.model.PointerGeometry(g.d0W,g.d0H,g.mirX,g.mirY,g.mirW,g.mirH));
            }
            public void checkDisplay0Size(){Point pt=readDisplay0RealSize();if(pt.x>0&&pt.y>0&&(pt.x!=DaemonApplication.LIFECYCLE.d0W()||pt.y!=DaemonApplication.LIFECYCLE.d0H()))updateMirrorGeometry(true);}
        });

    private static void updateMirrorCursorSurface(float x,float y,boolean pressing,boolean show){CURSOR_RENDERER.render(x,y,pressing,show);}
    private static void startMirrorCursorPoller(){stopMirrorCursorPoller();CURSOR_POLLER.start();}
    private static void stopMirrorCursorPoller(){CURSOR_POLLER.stop();CURSOR_RENDERER.cancelHide();boolean was=POINTER.stopCapture();
        if(was)notifyMirrorEdgeCapture(false,POINTER.x(),POINTER.y());CURSOR_RENDERER.clearVisibility();}

    private static final com.extbridge.daemon.repo.manager.AndroidDisplayWindowPolicy WINDOW_POLICY=
        new com.extbridge.daemon.repo.manager.AndroidDisplayWindowPolicy(()->sCtx,()->DaemonApplication.ANDROID_SERVICES.wm(),DaemonApplication::runCmdOut);
    private static void restoreGlobalFullscreenPrefs(){WINDOW_POLICY.restoreGlobalFullscreenPrefs();}
    private static void applyDisplayFullscreenPolicy(int id,boolean enable){WINDOW_POLICY.applyDisplayFullscreenPolicy(id,enable);}
    private static void applyDisplayLocalImePolicy(int id){WINDOW_POLICY.applyDisplayLocalImePolicy(id);}
    private static final com.extbridge.daemon.repo.manager.AndroidAppCompatLaunchRepository APP_RELAUNCH=
        new com.extbridge.daemon.repo.manager.AndroidAppCompatLaunchRepository(()->sCtx,()->DaemonApplication.ANDROID_SERVICES.atm(),()->DaemonApplication.ANDROID_SERVICES.mStartActivity(),DaemonApplication::makeExtLaunchOptionsForMode);
    private static final com.extbridge.daemon.service.AppCompatService APP_COMPAT=
        com.extbridge.daemon.app.AppCompatGraph.create(new com.extbridge.daemon.repo.AppCompatRepository(){
            public com.extbridge.daemon.model.AppRuleSnapshot load(){SettingsDomain.Rules rules=SETTINGS.loadRules();return new com.extbridge.daemon.model.AppRuleSnapshot(rules.entries,rules.rewrite);}
            public void save(Map<String,Integer> rules){SETTINGS.saveRules(rules);}
            public String shell(String... args){return runCmdOut(args);}
            public LaunchTarget prepare(String pkg){return APP_RELAUNCH.prepare(pkg);}
            public int desktopId(){return DaemonApplication.LIFECYCLE.desktopId();}public int mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode();}
            public void notifyHelper(){notifyHelperSync();}
        });
    private static void loadAppModes(){APP_COMPAT.load();}
    private static int getAppMode(String pkg){return APP_COMPAT.mode(pkg);}
    private static boolean shouldCompatOverridePkg(String pkg){return com.extbridge.daemon.service.AppCompatService.allowedPackage(pkg);}
    private static void applyAppModeCompat(String pkg,int mode,boolean force){APP_COMPAT.apply(pkg,mode,force);}
    private static void resetAppFullscreenCompatAll(){APP_COMPAT.restoreOwned();}

    private static final com.extbridge.daemon.repo.manager.AndroidDisplayModeControls MODE_PLATFORM=
        new com.extbridge.daemon.repo.manager.AndroidDisplayModeControls(()->sDm,DaemonApplication::findExternalDisplay,DaemonApplication::runCmdOut,(obj,key)->readIntField(obj,key,0));
    private static final com.extbridge.daemon.service.ProjectionConfigService CONFIG=
        com.extbridge.daemon.app.ProjectionConfigGraph.create(new com.extbridge.daemon.repo.ProjectionConfigRepository(){
            public com.extbridge.daemon.model.ProjectionConfigRecord load(com.extbridge.daemon.model.ProjectionConfigRecord d){
                SettingsDomain.Config c=SETTINGS.load(new SettingsDomain.Config(d.width,d.height,d.dpi,d.fps,d.fullscreen,d.rotation,d.sideMode,d.explicit));
                return c==null?null:new com.extbridge.daemon.model.ProjectionConfigRecord(c.w,c.h,c.dpi,c.fps,c.fullscreen,c.rotation,c.sideMode,c.hasUserConf);
            }
            public void save(com.extbridge.daemon.model.ProjectionConfigRecord d){SETTINGS.save(new SettingsDomain.Config(d.width,d.height,d.dpi,d.fps,d.fullscreen,d.rotation,d.sideMode,d.explicit));}
            public int fullscreenPolicy(){return DaemonApplication.LIFECYCLE.fullscreenPolicy();}public int sideMode(){return DaemonApplication.LIFECYCLE.sideMode();}
            public void loadPolicy(int fullscreen,int side){LIFECYCLE.loadPolicy(fullscreen,side);}
            public java.util.List<ReportedMode> reportedModes(){return MODE_PLATFORM.modes();}
            public com.extbridge.daemon.model.NativeModeFacts currentMode(){return MODE_PLATFORM.currentMode();}
            public int selectedId(){return MODE_PLATFORM.selectedId();}public int activeId(){return DaemonApplication.LIFECYCLE.extId();}public int mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode();}
            public boolean schedulerAvailable(){return sHandler!=null;}
            public void sleep(long ms){SystemClock.sleep(ms);}
            public void post(Runnable r,long delay){postForLease(()->{synchronized(sDisplayLock){r.run();}},delay);}
            public void resizeOrRebuild(){liveResizeOrRebuild();}
            public void requestMirrorRebuild(){LIFECYCLE.requestMirrorRebuild();}
            public void transform(){applySurfaceTransform();}
            public void reassert(){DaemonApplication.reassert();}
            public void notifyHelper(){notifyHelperSync();}
        });
    private static Point readDisplay0RealSize(){return MODE_PLATFORM.readDisplay0Size();}
    private static void loadConf(){if(!CONFIG.load())return;LIFECYCLE.resetMirror();if(CONFIG.explicit())POINTER.center(CONFIG.virtualWidth()*.5f,CONFIG.virtualHeight()*.5f);loadAppModes();}

    private static boolean applyConfig(int w,int h,int dpi,int fps,int mode,int rot){synchronized(sDisplayLock){return CONFIG.apply(w,h,dpi,fps,mode,rot);}}

    private static int setRotation(int req){synchronized(sDisplayLock){return CONFIG.rotate(req);}}

    private static final com.extbridge.daemon.repo.manager.AndroidDaemonServices ANDROID_SERVICES=new com.extbridge.daemon.repo.manager.AndroidDaemonServices();
    private static final com.extbridge.daemon.repo.manager.AndroidDaemonControlServer CONTROL_SERVER=
        new com.extbridge.daemon.repo.manager.AndroidDaemonControlServer(DaemonApplication::isTrustedDaemonServerUid,DaemonApplication::isTrustedCaller,
            ()->sShuttingDown,()->{sShuttingDown=true;cleanupDisplay(true);},()->enqueuePushBinderToHelper(false));
    private static final com.extbridge.daemon.repo.manager.AndroidDaemonPeerChannel PEER=
        com.extbridge.daemon.app.DaemonPeerGraph.create(HELPER_TRANSPORT,()->sCtx,()->sCtlBinder,()->sShuttingDown,
            DaemonApplication::getVerifiedHelperUid,DaemonApplication::isTrustedCaller,DaemonApplication::releaseStaleMouseDragOnHelperDeath,sBinderPushExec,sBgIoExec);
    private static IBinder createDaemonBinder(){
        return new com.extbridge.daemon.controller.DaemonBinderEntry(DaemonApplication::isTrustedCaller,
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
            public int desktopId(){return DaemonApplication.LIFECYCLE.desktopId();}public int sideId(){return DaemonApplication.LIFECYCLE.sideId();}public int externalId(){return DaemonApplication.LIFECYCLE.extId();}
            public int mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode();}public int inputMode(){return INPUT_ROUTING.mode();}
            public boolean suspended(){return DaemonApplication.LIFECYCLE.suspended();}public boolean schedulerAvailable(){return sHandler!=null;}
            public boolean fullscreenPolicy(){return DaemonApplication.LIFECYCLE.fullscreenPolicy()==1;}public long uptime(){return SystemClock.uptimeMillis();}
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

    private static void enforceRunningExtTasksFullscreen(boolean apply){TASK_ACTIONS.enforce(apply);}
    private static void sanitizeSystemHomeTasks(boolean startup){TASK_ACTIONS.sanitize(startup);}
    private static void scheduleHomeSanitize(){
        long gen=DaemonApplication.LIFECYCLE.generation();
        sBgIoExec.execute(()->{synchronized(sDisplayLock){if(LIFECYCLE.canRunLease(gen))sanitizeSystemHomeTasks(false);}});
    }

    private static final com.extbridge.daemon.repo.manager.AndroidInputFocusRepository INPUT_FOCUS=
        new com.extbridge.daemon.repo.manager.AndroidInputFocusRepository(()->ANDROID_SERVICES.atm(),()->ANDROID_SERVICES.wm(),()->ANDROID_SERVICES.mFocusTopTask(),()->ANDROID_SERVICES.mMoveDisplayToTop());
    private static final com.extbridge.daemon.repo.manager.AndroidKeyboardEvents KEY_EVENTS=
        new com.extbridge.daemon.repo.manager.AndroidKeyboardEvents(INPUT_EVENTS);
    private static final com.extbridge.daemon.service.KeyboardService KEYBOARD=
        com.extbridge.daemon.app.KeyboardGraph.create(new com.extbridge.daemon.repo.KeyboardRuntimeRepository(){
            public boolean validExternal(){return DaemonApplication.LIFECYCLE.extId()>0&&DaemonApplication.LIFECYCLE.accepted()&&!DaemonApplication.LIFECYCLE.suspended()&&findExternalDisplay()!=null;}
            public boolean injectionAvailable(){return ANDROID_SERVICES.iIm()!=null&&ANDROID_SERVICES.mInjectInput()!=null;}
            public int mirrorMode(){return DaemonApplication.LIFECYCLE.mirrorMode();}public int desktopId(){return DaemonApplication.LIFECYCLE.desktopId();}
            public boolean helperTopDefault(){return TASK_ACTIONS.helperTopDisplay0();}
            public void focus(int id){INPUT_FOCUS.focus(id);}
            public com.extbridge.daemon.model.InjectionOutcome keyPair(int id,int code,int meta){return KEY_EVENTS.keyPair(id,code,meta);}
            public void ascii(int id,String text){KEY_EVENTS.ascii(id,text);}
            public void backFallback(int id){KEY_EVENTS.backFallback(id,DaemonApplication::runCmdOut);}
        });
    private static void focusDisplayForKey(int display){INPUT_FOCUS.focus(display);}
    private static void reassertDisplay0FocusForMirrorCapture(){if(DaemonApplication.LIFECYCLE.mirrorMode()==1&&POINTER.captured())INPUT_FOCUS.reassertDefault();}

    private static final com.extbridge.daemon.repo.manager.AndroidSelectedLegacyDisplay SELECTED_PLATFORM=
        new com.extbridge.daemon.repo.manager.AndroidSelectedLegacyDisplay(()->sDm,(id,gen)->displaySession!=null&&displaySession.matches(id,gen));
    private static final com.extbridge.daemon.repo.manager.AndroidProjectionAttachmentPlatform ATTACH_PLATFORM=
        new com.extbridge.daemon.repo.manager.AndroidProjectionAttachmentPlatform(OUTPUT_RESOURCES,()->sDm,()->ANDROID_SERVICES.wm(),()->ANDROID_SERVICES.mMirrorDisplay(),()->ANDROID_SERVICES.mReplaceContent(),DaemonApplication::applyDisplayLocalImePolicy);
    private static final com.extbridge.daemon.repo.manager.AndroidMirrorGeometryListener MIRROR_LISTENER=
        new com.extbridge.daemon.repo.manager.AndroidMirrorGeometryListener(()->sDm,()->sHandler,
            ()->!sShuttingDown&&DaemonApplication.LIFECYCLE.mirrorMode()==1,
            ()->{if(OUTPUT_RESOURCES.getMir0Sc()!=null)updateMirrorGeometry(true);},DaemonApplication::postForLease);
    private static final com.extbridge.daemon.service.ProjectionRuntimeService LIFECYCLE=
        com.extbridge.daemon.app.ProjectionRuntimeGraph.create(new com.extbridge.daemon.repo.ProjectionRuntimeRepository(){
            public boolean shuttingDown(){return sShuttingDown;}
            public long uptime(){return SystemClock.uptimeMillis();}
            public boolean helperAlive(){return PEER.alive();}public long lastPushAttempt(){return PEER.lastAttempt();}
            public boolean helperRunning(){return isHelperProcessRunning();}public void push(boolean force){enqueuePushBinderToHelper(force);}public void notifyHelper(){notifyHelperSync();}
            public void scheduleHomeSanitize(){DaemonApplication.scheduleHomeSanitize();}
            public boolean retryFailedRelease(){return VIRTUALS.retryFailed();}public boolean upstreamPresent(){return SELECTED_PLATFORM.upstreamPresent();}
            public void refreshCatalog(){if(displaySession!=null)displaySession.refresh();}
            public com.extbridge.common.model.Screen selected(){return displaySession==null?null:displaySession.legacyTarget();}
            public boolean matches(int id,long gen){return displaySession!=null&&displaySession.matches(id,gen);}
            public void suspendCatalog(){if(displaySession!=null)displaySession.suspend();}
            public int resolvedExternalId(){Display d=findExternalDisplay();return d==null?-1:d.getDisplayId();}
            public void cleanup(boolean unbind){cleanupDisplay(unbind);}
            public void updateLegacy(int id,boolean size,boolean fps){legacyProjection.update(id,size,fps);}
            public boolean desktopPresent(){return OUTPUT_RESOURCES.getVd()!=null;}public boolean sidePresent(){return OUTPUT_RESOURCES.getSideVd()!=null;}
            public boolean mirrorPresent(){return OUTPUT_RESOURCES.getMir0Sc()!=null;}public boolean rootPresent(){return OUTPUT_RESOURCES.getRootSc()!=null;}
            public boolean mirrorLayoutReady(){return OUTPUT_RESOURCES.getRootSc()!=null&&OUTPUT_RESOURCES.getBgSc()!=null&&OUTPUT_RESOURCES.getMir0Sc()!=null&&OUTPUT_RESOURCES.getMir0WrapSc()!=null&&sDm!=null;}
            public boolean resizeReady(){return OUTPUT_RESOURCES.getMirrorSc()!=null;}
            public void prepareDesktopConfig(){CONFIG.prepareDesktop();}
            public int physicalW(){return CONFIG.physicalWidth();}public int physicalH(){return CONFIG.physicalHeight();}public float physicalFps(){return CONFIG.physicalFps();}
            public int width(){return CONFIG.virtualWidth();}public int height(){return CONFIG.virtualHeight();}public int dpi(){return CONFIG.dpi();}
            public float fps(){return CONFIG.virtualFps();}public int rotation(){return CONFIG.rotation();}
            public com.extbridge.daemon.model.PhysicalModeDelta observeCurrent(){return CONFIG.observeCurrent();}
            public void saveConfig(){CONFIG.save();}
            public boolean prepareDesktopSurface(int w,int h,float fps,java.util.function.Consumer<String> render)throws Exception{return ATTACH_PLATFORM.prepareDesktopSurface(w,h,fps,render);}
            public com.extbridge.daemon.model.DesktopAttachment createDesktop(int w,int h,int dpi,float fps,int flags)throws Exception{return ATTACH_PLATFORM.createDesktop(w,h,dpi,fps,flags);}
            public void desktopMirrorFallback(int id)throws Exception{ATTACH_PLATFORM.desktopMirrorFallback(id);}
            public boolean prepareMirrorMain()throws Exception{return ATTACH_PLATFORM.prepareMirrorMain();}
            public void stockMirror(int id){ATTACH_PLATFORM.stockMirror(id);}
            public void prepareSideSurface(int w,int h)throws Exception{ATTACH_PLATFORM.prepareSideSurface(w,h);}
            public com.extbridge.daemon.model.SideAttachment createSide(int w,int h,int dpi,float fps)throws Exception{return ATTACH_PLATFORM.createSide(w,h,dpi,fps);}
            public boolean sideSurfacePresent(){return OUTPUT_RESOURCES.getSideSurf()!=null;}
            public void releaseFailedSide(int id){OUTPUT_RESOURCES.releaseFailedSide(id);}
            public void windowPolicy(int id,boolean enable){applyDisplayFullscreenPolicy(id,enable);}
            public void initializeCursor(){try{ATTACH_PLATFORM.initializeCursor(CURSOR_RENDERER,POINTER.x(),POINTER.y());}catch(Exception e){throw new RuntimeException(e);}}
            public void registerMirrorListener(){MIRROR_LISTENER.register();}
            public void unregisterMirrorListener(){MIRROR_LISTENER.unregister();}
            public void startCursor(){startMirrorCursorPoller();}public void stopCursor(){stopMirrorCursorPoller();}
            public int[] display0Size(){Point p=readDisplay0RealSize();return new int[]{p.x,p.y};}
            public void mirrorLayout(int pw,int ph,int dw,int dh,int x,int y,int w,int h,float fit,int side,int margin,int left,int top,boolean horiz,boolean vert,boolean single)throws Exception{OUTPUT_RESOURCES.applyMirrorLayout(pw,ph,dw,dh,x,y,w,h,fit,side,margin,left,top,horiz,vert,single);}
            public boolean desktopTransform(int pw,int ph,int w,int h,int rot){return OUTPUT_RESOURCES.applyDesktopTransform(pw,ph,w,h,rot);}
            public boolean canReplace(){return ATTACH_PLATFORM.canReplace();}
            public boolean reassert(int id){return ATTACH_PLATFORM.reassert(id);}
            public void unbind(int id){if(SELECTED_PLATFORM.same(LIFECYCLE.target(),id))ATTACH_PLATFORM.unbind(id);}
            public boolean oldGestureValid(boolean mirror,int drag){return ATTACH_PLATFORM.oldGestureValid(mirror,drag);}
            public boolean resizeDesktop(int id,int w,int h,int dpi,float fps)throws Exception{return ATTACH_PLATFORM.resizeDesktop(id,w,h,dpi,fps);}
            public void pointerCenter(float x,float y,boolean mirror){if(mirror)POINTER.centerMirror(x,y);else POINTER.center(x,y);}
            public void pointerLimit(float x,float y){POINTER.limit(x,y);}
            public void syncInput(){DaemonApplication.syncInput();}public void launchLauncher(){DaemonApplication.launchLauncher();}
            public boolean splitActive(){return SPLIT.active();}public void splitExitIfActive(){SPLIT.exitIfActive();}
            public void relayoutSplit(){SPLIT.relayout(false);}public void fullscreenLauncher(){SPLIT.fullscreenLauncher();}
            public void grantWidget(){grantAppWidgetBind();}public boolean schedulerAvailable(){return sHandler!=null;}
            public void post(Runnable r,long delay){postForLease(r,delay);}public void tick(){DaemonApplication.tick();}
            public void resetOwnedCompat(){APP_COMPAT.restoreOwned();}
            public java.util.List<Integer> collectTasks(int id){return TASK_ACTIONS.collect(id);}
            public boolean taskPlatformAvailable(){return ANDROID_SERVICES.atm()!=null;}
            public void moveTask(int tid,int id){TASK_ACTIONS.moveExisting(tid,id);}
        });
    private static boolean hasUpstreamVirtualDisplay(){return SELECTED_PLATFORM.upstreamPresent();}
    private static Display findExternalDisplay(){return SELECTED_PLATFORM.resolve(LIFECYCLE.target(),LIFECYCLE.suspended());}
    private static void tick(){LIFECYCLE.beforeTick();synchronized(sDisplayLock){LIFECYCLE.tickLocked();}}
    private static void attachDisplay(int id){LIFECYCLE.attachDesktop(id);}
    private static void attachMirrorDisplay(int id){LIFECYCLE.attachMirror(id);}
    private static boolean updateMirrorGeometry(boolean notify){return LIFECYCLE.updateMirrorGeometry(notify);}
    private static boolean applySurfaceTransform(){return LIFECYCLE.applyTransform();}
    private static boolean reassert(){return LIFECYCLE.reassert();}
    private static void failedLegacyAttach(String reason){LIFECYCLE.failAttach(reason);}
    private static void unregisterMirrorDisplayListener(){MIRROR_LISTENER.unregister();}
    private static void liveResizeOrRebuild(){LIFECYCLE.liveResize();}
}
