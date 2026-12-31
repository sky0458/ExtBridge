package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.PointerRuntimeRepository;
/** Owns cursor, captured target, held buttons/down-time and edge crossing cooldown. */
public final class PointerMotionDomain{
    private final PointerRuntimeRepository repo;
    private final Object lock=new Object();
    private static final int EDGE_MARGIN_MIN_PX=48;
    private volatile float x=1280f,y=720f;
    private volatile int buttons,dragDisplay=-1;
    private long mouseDownTime,sideDownTime;
    private volatile boolean captured,justExited,hasPoll;
    private volatile long lastTouchpad,lastCaptureAction,edgeCooldown;
    private volatile float lastPollX=-1f,lastPollY=-1f;
    public PointerMotionDomain(PointerRuntimeRepository repo){this.repo=repo;}
    public float x(){return x;}public float y(){return y;}
    public boolean captured(){return captured;}public int dragDisplay(){return dragDisplay;}
    public boolean gestureActive(){return captured||buttons!=0;}
    public float[] position(){synchronized(lock){return new float[]{x,y};}}
    public void center(float x,float y){synchronized(lock){this.x=x;this.y=y;}}
    public void centerMirror(float x,float y){synchronized(lock){dragDisplay=-1;this.x=x;this.y=y;}}
    public void limit(float maxX,float maxY){synchronized(lock){x=Math.min(x,maxX);y=Math.min(y,maxY);}}
    public void resetPoll(){hasPoll=false;}
    public void clearGesture(){synchronized(lock){buttons=0;mouseDownTime=0L;sideDownTime=0L;dragDisplay=-1;captured=false;}}
    public boolean stopCapture(){
        synchronized(lock){
            boolean was=captured;clearGesture();hasPoll=false;justExited=false;return was;
        }
    }
    /** Move detection/cooldown and capture routing for a sampled display-0 physical pointer. */
    public boolean pollSample(float px,float py,long now,PointerGeometry g){
        if(!Float.isFinite(px)||!Float.isFinite(py)||px< -1f||py< -1f||px>g.d0W+1f||py>g.d0H+1f)return false;
        synchronized(lock){
            boolean moved=!hasPoll||Math.abs(px-lastPollX)>.25f||Math.abs(py-lastPollY)>.25f;
            if(!moved)return false;
            boolean first=!hasPoll;float prevX=lastPollX,prevY=lastPollY;
            lastPollX=px;lastPollY=py;hasPoll=true;
            if(!first&&now-lastTouchpad>350L){
                boolean away=px>10f&&px<g.d0W-10f&&py>10f&&py<g.d0H-10f;
                if(justExited&&away)justExited=false;
                float[] entry=now>=edgeCooldown&&!justExited?computeEdgeEntryPoint(px,py,prevX,prevY,false):null;
                if(entry!=null){
                    captured=true;lastCaptureAction=now;x=entry[0];y=entry[1];
                    repo.render(x,y,false,true);repo.notifyCapture(true,entry[0],entry[1]);
                }else{
                    float mx=g.mirX+Math.max(0f,Math.min(g.d0W,px))*(g.mirW/(float)Math.max(1,g.d0W));
                    float my=g.mirY+Math.max(0f,Math.min(g.d0H,py))*(g.mirH/(float)Math.max(1,g.d0H));
                    x=Math.max(0f,Math.min(repo.physicalW()-1f,mx));y=Math.max(0f,Math.min(repo.physicalH()-1f,my));
                    repo.render(x,y,false,true);
                }
            }
            return true;
        }
    }
    private boolean isPointInMirrorMain(float cx,float cy){return repo.insideMain(cx,cy);}

    private int resolveMirrorTargetDisplay(float cx, float cy) {
        if (isPointInMirrorMain(cx, cy)) return 0;
        return (repo.sideId() > 0) ? repo.sideId() : 0;
    }

    private float[] mapPointer(boolean mirror,int target,float cx,float cy){return repo.map(mirror,target,cx,cy);}

    public void releaseStaleMouseDragOnHelperDeath() {
        synchronized (lock) {
            try {
                long now = repo.uptime();
                if (buttons != 0) {
                    boolean mirror = (repo.mirrorMode() == 1);
                    int disp = mirror
                            ? (dragDisplay >= 0 ? dragDisplay : resolveMirrorTargetDisplay(x, y))
                            : repo.desktopId();
                    int prevBtns = buttons;
                    buttons = 0;
                    dragDisplay = -1;
                    mouseDownTime = 0L;
                    if (disp >= 0 && repo.injectionAvailable()) {
                        float[] mapped=mapPointer(mirror,disp,x,y);
                        float tx=mapped[0],ty=mapped[1];
                        if (mirror && disp == repo.sideId() && repo.sideId() > 0 && (prevBtns & PointerEventCode.BUTTON_PRIMARY) != 0) {
                            dispatchTouchMotion(PointerEventCode.ACTION_UP, now, tx, ty, disp);
                        } else {
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_RELEASE, now, tx, ty, 0, prevBtns, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_UP, now, tx, ty, 0, 0, 0f, 0f, disp);
                        }
                    }
                }
                if (sideDownTime > 0L) {
                    long downTime = sideDownTime;
                    sideDownTime = 0L;
                    if (repo.mirrorMode() == 1 && repo.sideId() > 0) {
                        dispatchTouchMotionWithDownTime(PointerEventCode.ACTION_CANCEL, now, downTime, x, y, repo.sideId());
                    }
                }
                if (captured) {
                    captured = false;
                    repo.render(x, y, false, false);
                }
            } catch (Throwable ignored) {}
        }
    }

    public void injectMouseActionLocked(int type, float a1, float a2) {
        if (!repo.validExternal()) return;
        if (!Float.isFinite(a1) || !Float.isFinite(a2)) return;
        boolean triggerBackAfterLock = false;
        synchronized (lock) {
            try {
                boolean mirror = (repo.mirrorMode() == 1);
                if ((!mirror && repo.desktopId() <= 0) || (mirror && (repo.physicalW() <= 0 || repo.physicalH() <= 0))) return;
                if (!repo.injectionAvailable()) return;
                lastTouchpad = repo.uptime();
                float maxX = mirror ? (repo.physicalW() - 1f) : (repo.virtualW() - 1f);
                float maxY = mirror ? (repo.physicalH() - 1f) : (repo.virtualH() - 1f);
                if (!Float.isFinite(x)) x = maxX * 0.5f;
                if (!Float.isFinite(y)) y = maxY * 0.5f;
                long now = repo.uptime();
                switch (type) {
                    case 0: { // MOVE_REL
                        x = Math.max(0f, Math.min(maxX, x + a1));
                        y = Math.max(0f, Math.min(maxY, y + a2));
                        int disp = mirror
                                ? (dragDisplay >= 0 ? dragDisplay : resolveMirrorTargetDisplay(x, y))
                                : repo.desktopId();
                        float[] mapped=mapPointer(mirror,disp,x,y);
                        float tx=mapped[0],ty=mapped[1];
                        if (mirror && disp == repo.sideId() && repo.sideId() > 0 && buttons != 0) {
                            dispatchTouchMotion(PointerEventCode.ACTION_MOVE, now, tx, ty, disp);
                        } else {
                            dispatchMouseMotion(buttons != 0 ? PointerEventCode.ACTION_MOVE : PointerEventCode.ACTION_HOVER_MOVE,
                                    now, tx, ty, buttons, 0, 0f, 0f, disp);
                        }
                        break;
                    }
                    case 1: { // LEFT_CLICK
                        int disp = mirror ? resolveMirrorTargetDisplay(x, y) : repo.desktopId();
                        float[] mapped=mapPointer(mirror,disp,x,y);
                        float tx=mapped[0],ty=mapped[1];
                        if (mirror && disp == repo.sideId() && repo.sideId() > 0) {
                            mouseDownTime = now - 20;
                            dispatchTouchMotion(PointerEventCode.ACTION_DOWN, now - 20, tx, ty, disp);
                            dispatchTouchMotion(PointerEventCode.ACTION_UP, now, tx, ty, disp);
                            repo.sidePostChecks();
                        } else {
                            dispatchMouseMotion(PointerEventCode.ACTION_HOVER_MOVE, now - 25, tx, ty, 0, 0, 0f, 0f, disp);
                            mouseDownTime = now - 20;
                            dispatchMouseMotion(PointerEventCode.ACTION_DOWN, now - 20, tx, ty, PointerEventCode.BUTTON_PRIMARY, 0, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_PRESS, now - 20, tx, ty, PointerEventCode.BUTTON_PRIMARY, PointerEventCode.BUTTON_PRIMARY, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_RELEASE, now, tx, ty, 0, PointerEventCode.BUTTON_PRIMARY, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_UP, now, tx, ty, 0, 0, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_HOVER_MOVE, now, tx, ty, 0, 0, 0f, 0f, disp);
                            if (!mirror && disp == repo.desktopId() && repo.schedulerAvailable()) {
                                final int targetVd = disp;
                                repo.post(() -> {
                                    if (repo.mirrorMode() == 0 && repo.desktopId() == targetVd) {
                                        repo.focus(targetVd);
                                    }
                                }, 35L);
                            }
                        }
                        break;
                    }
                    case 2: { // RIGHT_CLICK / BACK (a1 > 0.5f => explicit context secondary click)
                        int disp = mirror ? resolveMirrorTargetDisplay(x, y) : repo.desktopId();
                        boolean forceContextButton = (a1 > 0.5f)
                                || (mirror && disp == repo.sideId() && repo.sideId() > 0)
                                || (mirror && disp == 0 && repo.helperTopDisplay0());
                        if (forceContextButton) {
                            float[] mapped=mapPointer(mirror,disp,x,y);
                            float tx=mapped[0],ty=mapped[1];
                            dispatchMouseMotion(PointerEventCode.ACTION_HOVER_MOVE, now - 25, tx, ty, 0, 0, 0f, 0f, disp);
                            mouseDownTime = now - 20;
                            dispatchMouseMotion(PointerEventCode.ACTION_DOWN, now - 20, tx, ty, PointerEventCode.BUTTON_SECONDARY, 0, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_PRESS, now - 20, tx, ty, PointerEventCode.BUTTON_SECONDARY, PointerEventCode.BUTTON_SECONDARY, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_RELEASE, now, tx, ty, 0, PointerEventCode.BUTTON_SECONDARY, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_UP, now, tx, ty, 0, 0, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_HOVER_MOVE, now, tx, ty, 0, 0, 0f, 0f, disp);
                        } else {
                            triggerBackAfterLock = true;
                        }
                        break;
                    }
                    case 3: { // LEFT_DOWN (drag)
                        mouseDownTime = now;
                        buttons = PointerEventCode.BUTTON_PRIMARY;
                        int disp = mirror ? resolveMirrorTargetDisplay(x, y) : repo.desktopId();
                        dragDisplay = mirror ? disp : -1;
                        float[] mapped=mapPointer(mirror,disp,x,y);
                        float tx=mapped[0],ty=mapped[1];
                        if (mirror && disp == repo.sideId() && repo.sideId() > 0) {
                            dispatchTouchMotion(PointerEventCode.ACTION_DOWN, now, tx, ty, disp);
                        } else {
                            dispatchMouseMotion(PointerEventCode.ACTION_DOWN, now, tx, ty, PointerEventCode.BUTTON_PRIMARY, 0, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_PRESS, now, tx, ty, PointerEventCode.BUTTON_PRIMARY, PointerEventCode.BUTTON_PRIMARY, 0f, 0f, disp);
                        }
                        break;
                    }
                    case 4: { // LEFT_UP (drag end)
                        int disp = mirror ? (dragDisplay >= 0 ? dragDisplay : resolveMirrorTargetDisplay(x, y)) : repo.desktopId();
                        dragDisplay = -1;
                        buttons = 0;
                        float[] mapped=mapPointer(mirror,disp,x,y);
                        float tx=mapped[0],ty=mapped[1];
                        if (mirror && disp == repo.sideId() && repo.sideId() > 0) {
                            dispatchTouchMotion(PointerEventCode.ACTION_UP, now, tx, ty, disp);
                            repo.sidePostChecks();
                        } else {
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_RELEASE, now, tx, ty, 0, PointerEventCode.BUTTON_PRIMARY, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_UP, now, tx, ty, 0, 0, 0f, 0f, disp);
                            dispatchMouseMotion(PointerEventCode.ACTION_HOVER_MOVE, now + 5, tx, ty, 0, 0, 0f, 0f, disp);
                            if (!mirror && disp == repo.desktopId() && repo.schedulerAvailable()) {
                                final int targetVd = disp;
                                repo.post(() -> {
                                    if (repo.mirrorMode() == 0 && repo.desktopId() == targetVd) {
                                        repo.focus(targetVd);
                                    }
                                }, 35L);
                            }
                        }
                        break;
                    }
                    case 5: { // SCROLL (hscroll=a1, vscroll=a2)
                        int disp = mirror ? resolveMirrorTargetDisplay(x, y) : repo.desktopId();
                        float[] mapped=mapPointer(mirror,disp,x,y);
                        float tx=mapped[0],ty=mapped[1];
                        dispatchMouseMotion(PointerEventCode.ACTION_SCROLL, now, tx, ty, buttons, 0, a1, a2, disp);
                        break;
                    }
                    case 7: { // MOVE_ABS
                        x = Math.max(0f, Math.min(maxX, a1));
                        y = Math.max(0f, Math.min(maxY, a2));
                        int disp = mirror
                                ? (dragDisplay >= 0 ? dragDisplay : resolveMirrorTargetDisplay(x, y))
                                : repo.desktopId();
                        float[] mapped=mapPointer(mirror,disp,x,y);
                        float tx=mapped[0],ty=mapped[1];
                        if (mirror && disp == repo.sideId() && repo.sideId() > 0 && buttons != 0) {
                            dispatchTouchMotion(PointerEventCode.ACTION_MOVE, now, tx, ty, disp);
                        } else {
                            dispatchMouseMotion(buttons != 0 ? PointerEventCode.ACTION_MOVE : PointerEventCode.ACTION_HOVER_MOVE,
                                    now, tx, ty, buttons, 0, 0f, 0f, disp);
                        }
                        break;
                    }
                }
                if (mirror) {
                    repo.render(x, y, buttons != 0 || type == 3, true);
                }
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }
        if (triggerBackAfterLock) {
            repo.back();
        }
    }

    public void handleSideDirectTouchLocked(int action, float sx, float sy) {
        if (!repo.validExternal()) return;
        if (!Float.isFinite(sx) || !Float.isFinite(sy)) return;
        synchronized (lock) {
            try {
                if (repo.mirrorMode() != 1 || repo.sideId() <= 0 || !repo.injectionAvailable()) return;
                long now = repo.uptime();
                if (action == PointerEventCode.ACTION_DOWN) {
                    sideDownTime = now;
                }
                float cx = Math.max(0f, Math.min(Math.max(1, repo.physicalW()) - 1f, sx));
                float cy = Math.max(0f, Math.min(Math.max(1, repo.physicalH()) - 1f, sy));
                dispatchTouchMotionWithDownTime(action, now, sideDownTime > 0 ? sideDownTime : now, cx, cy, repo.sideId());
                if (action == PointerEventCode.ACTION_UP || action == PointerEventCode.ACTION_CANCEL) {
                    sideDownTime = 0L;
                    if (action == PointerEventCode.ACTION_UP) {
                        repo.sidePostChecks();
                    }
                }
                if (repo.cursorVisible()) {
                    repo.render(cx, cy, false, false);
                }
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }
    }

    public boolean handleCapturedMirrorMouseLocked(int actionType, float a1, float a2, float a3) {
        if (!repo.validExternal()) return false;
        if (!Float.isFinite(a1) || !Float.isFinite(a2) || !Float.isFinite(a3)) return false;
        synchronized (lock) {
            try {
                if (repo.mirrorMode() != 1 || repo.sideId() <= 0 || repo.physicalW() <= 0 || repo.physicalH() <= 0) {
                    captured = false;
                    return false;
                }
                if (actionType == 9) { // REASSERT_D0_FOCUS while keeping sidebar capture alive
                    if (!captured) return false;
                    repo.reassertDisplay0();
                    return true;
                }
                if (!captured && actionType != 5) {
                    return false;
                }
                long now = repo.uptime();
                lastCaptureAction = now;
                if (actionType == 5) {
                    // Explicit local interrupt (finger touch on Display 0 / ESC / mode exit):
                    // NEVER clamp x out of the sidebar to cause a phantom jump; release cleanly!
                    if (buttons != 0) {
                        if ((buttons & PointerEventCode.BUTTON_PRIMARY) != 0) {
                            dispatchTouchMotion(PointerEventCode.ACTION_UP, now, x, y, repo.sideId());
                        } else {
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_RELEASE, now, x, y, 0, buttons, 0f, 0f, repo.sideId());
                            dispatchMouseMotion(PointerEventCode.ACTION_UP, now, x, y, 0, 0, 0f, 0f, repo.sideId());
                        }
                        buttons = 0;
                        mouseDownTime = 0L;
                    }
                    captured = false;
                    hasPoll = false;
                    justExited = false;
                    edgeCooldown = now + 320L;
                    repo.render(x, y, false, false);
                    return false;
                }

                PointerGeometry g = repo.geometry();
                if (!Float.isFinite(x)) x = repo.physicalW() * 0.5f;
                if (!Float.isFinite(y)) y = repo.physicalH() * 0.5f;
                float nx = (actionType == 0) ? Math.max(0f, Math.min(repo.physicalW() - 1f, x + a1)) : x;
                float ny = (actionType == 0) ? Math.max(0f, Math.min(repo.physicalH() - 1f, y + a2)) : y;

                boolean hasHorizMargin = (repo.physicalW() - g.mirW >= EDGE_MARGIN_MIN_PX);
                boolean hasVertMargin = !hasHorizMargin && (repo.physicalH() - g.mirH >= EDGE_MARGIN_MIN_PX);
                boolean inHorizMain = !hasHorizMargin
                        || (nx >= g.mirX + (g.mirX >= EDGE_MARGIN_MIN_PX ? 4f : 0f)
                                && nx <= (g.mirX + g.mirW) - ((repo.physicalW() - g.mirX - g.mirW >= EDGE_MARGIN_MIN_PX) ? 5f : 0f));
                boolean inVertMain = !hasVertMargin
                        || (ny >= g.mirY + (g.mirY >= EDGE_MARGIN_MIN_PX ? 4f : 0f)
                                && ny <= (g.mirY + g.mirH) - ((repo.physicalH() - g.mirY - g.mirH >= EDGE_MARGIN_MIN_PX) ? 5f : 0f));
                boolean crossedBack = (actionType == 0) && (inHorizMain && inVertMain);
                if (crossedBack) {
                    if (buttons != 0) {
                        if ((buttons & PointerEventCode.BUTTON_PRIMARY) != 0) {
                            dispatchTouchMotion(PointerEventCode.ACTION_UP, now, x, y, repo.sideId());
                        } else {
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_RELEASE, now, x, y, 0, buttons, 0f, 0f, repo.sideId());
                            dispatchMouseMotion(PointerEventCode.ACTION_UP, now, x, y, 0, 0, 0f, 0f, repo.sideId());
                        }
                        buttons = 0;
                        mouseDownTime = 0L;
                    }
                    x = Math.max(g.mirX, Math.min(g.mirX + g.mirW - 1f, nx));
                    y = Math.max(g.mirY, Math.min(g.mirY + g.mirH - 1f, ny));
                    captured = false;
                    hasPoll = false;
                    justExited = true;
                    edgeCooldown = now + 700L;
                    repo.render(x, y, false, true);
                    return false;
                }

                captured = true;
                x = nx;
                y = ny;
                switch (actionType) {
                    case 0: { // MOVE_REL
                        if ((buttons & PointerEventCode.BUTTON_PRIMARY) != 0) {
                            dispatchTouchMotion(PointerEventCode.ACTION_MOVE, now, x, y, repo.sideId());
                        } else if (buttons != 0) {
                            dispatchMouseMotion(PointerEventCode.ACTION_MOVE, now, x, y, buttons, 0, 0f, 0f, repo.sideId());
                        } else {
                            dispatchMouseMotion(PointerEventCode.ACTION_HOVER_MOVE, now, x, y, 0, 0, 0f, 0f, repo.sideId());
                        }
                        break;
                    }
                    case 1: { // LEFT_DOWN
                        if (buttons == 0) {
                            mouseDownTime = now;
                            buttons = PointerEventCode.BUTTON_PRIMARY;
                            dispatchTouchMotion(PointerEventCode.ACTION_DOWN, now, x, y, repo.sideId());
                            repo.reassertDisplay0();
                        }
                        break;
                    }
                    case 2: { // LEFT_UP
                        if ((buttons & PointerEventCode.BUTTON_PRIMARY) != 0) {
                            buttons &= ~PointerEventCode.BUTTON_PRIMARY;
                            dispatchTouchMotion(PointerEventCode.ACTION_UP, now, x, y, repo.sideId());
                            mouseDownTime = 0L;
                            repo.sidePostChecks();
                        }
                        break;
                    }
                    case 4: { // SCROLL
                        dispatchMouseMotion(PointerEventCode.ACTION_SCROLL, now, x, y, buttons, 0, a1, a3, repo.sideId());
                        break;
                    }
                    case 6: { // SECONDARY / MIDDLE DOWN (a1 = button bitmask)
                        int btn = Math.round(a1);
                        if (btn == PointerEventCode.BUTTON_SECONDARY || btn == PointerEventCode.BUTTON_TERTIARY) {
                            mouseDownTime = now;
                            buttons |= btn;
                            dispatchMouseMotion(PointerEventCode.ACTION_DOWN, now, x, y, buttons, 0, 0f, 0f, repo.sideId());
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_PRESS, now, x, y, buttons, btn, 0f, 0f, repo.sideId());
                        }
                        break;
                    }
                    case 7: { // SECONDARY / MIDDLE UP (a1 = button bitmask)
                        int btn = Math.round(a1);
                        if (btn == PointerEventCode.BUTTON_SECONDARY || btn == PointerEventCode.BUTTON_TERTIARY) {
                            buttons &= ~btn;
                            dispatchMouseMotion(PointerEventCode.ACTION_BUTTON_RELEASE, now, x, y, buttons, btn, 0f, 0f, repo.sideId());
                            dispatchMouseMotion(PointerEventCode.ACTION_UP, now, x, y, buttons, 0, 0f, 0f, repo.sideId());
                            dispatchMouseMotion(PointerEventCode.ACTION_HOVER_MOVE, now + 4, x, y, 0, 0, 0f, 0f, repo.sideId());
                            if (buttons == 0) mouseDownTime = 0L;
                        }
                        break;
                    }
                }
                repo.render(x, y, buttons != 0 || actionType == 1, true);
                return true;
            } catch (Throwable t) {
                t.printStackTrace();
                captured = false;
                return false;
            }
        }
    }

    public boolean triggerEdgeHoverEntry(float ptX, float ptY) {
        if (!Float.isFinite(ptX) || !Float.isFinite(ptY)) return false;
        synchronized (lock) {
            if (captured) return true;
            long now = repo.uptime();
            if (now < edgeCooldown || now - lastTouchpad < 350L || justExited) return false;
            float[] entry = computeEdgeEntryPoint(ptX, ptY, ptX, ptY, true);
            if (entry == null) return false;
            captured = true;
            lastCaptureAction = now;
            x = entry[0];
            y = entry[1];
            repo.render(x, y, false, true);
            return true;
        }
    }

    private float[] computeEdgeEntryPoint(float ptX, float ptY, float prevX, float prevY, boolean fromHoverSensor) {
        PointerGeometry g = repo.geometry();
        if (repo.mirrorMode() != 1 || repo.mirrorSideMode() <= 0 || repo.sideId() <= 0 || g.d0W <= 0 || g.d0H <= 0 || g.mirW <= 0 || g.mirH <= 0) {
            return null;
        }
        float mappedX = Math.max(0f, Math.min(repo.physicalW() - 1f, g.mirX + ptX * (g.mirW / (float) g.d0W)));
        float mappedY = Math.max(0f, Math.min(repo.physicalH() - 1f, g.mirY + ptY * (g.mirH / (float) g.d0H)));
        // Horizontal wings
        if (g.mirX >= EDGE_MARGIN_MIN_PX) {
            boolean hit = fromHoverSensor ? (ptX <= 4.5f) : (prevX > 2.5f && ptX <= 2.5f);
            if (hit) return new float[]{Math.max(0f, g.mirX - 10f), mappedY};
        }
        int rightMargin = repo.physicalW() - (g.mirX + g.mirW);
        if (rightMargin >= EDGE_MARGIN_MIN_PX) {
            boolean hit = fromHoverSensor ? (ptX >= g.d0W - 5.5f) : (prevX < g.d0W - 3.5f && ptX >= g.d0W - 3.5f);
            if (hit) return new float[]{Math.min(repo.physicalW() - 1f, g.mirX + g.mirW + 10f), mappedY};
        }
        // Vertical wings (when horizontal margin doesn't exist)
        if (repo.physicalW() - g.mirW < EDGE_MARGIN_MIN_PX) {
            if (g.mirY >= EDGE_MARGIN_MIN_PX) {
                boolean hit = fromHoverSensor ? (ptY <= 4.5f) : (prevY > 2.5f && ptY <= 2.5f);
                if (hit) return new float[]{mappedX, Math.max(0f, g.mirY - 10f)};
            }
            int bottomMargin = repo.physicalH() - (g.mirY + g.mirH);
            if (bottomMargin >= EDGE_MARGIN_MIN_PX) {
                boolean hit = fromHoverSensor ? (ptY >= g.d0H - 5.5f) : (prevY < g.d0H - 3.5f && ptY >= g.d0H - 3.5f);
                if (hit) return new float[]{mappedX, Math.min(repo.physicalH() - 1f, g.mirY + g.mirH + 10f)};
            }
        }
        return null;
    }

    private void dispatchTouchMotion(int action, long now, float x, float y, int targetDisplayId) {
        dispatchTouchMotionWithDownTime(action, now, mouseDownTime > 0 ? mouseDownTime : now, x, y, targetDisplayId);
    }

    private void dispatchTouchMotionWithDownTime(int action,long now,long down,float x,float y,int target){repo.touch(action,now,down,x,y,target);}

    private void dispatchMouseMotion(int action,long now,float x,float y,int buttons,int actionButton,float h,float v,int target)throws Exception{repo.mouse(action,now,mouseDownTime,x,y,buttons,actionButton,h,v,target);}
}
