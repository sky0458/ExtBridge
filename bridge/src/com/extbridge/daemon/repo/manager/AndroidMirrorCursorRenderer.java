package com.extbridge.daemon.repo.manager;
import android.graphics.*;
import android.view.Surface;
import android.os.*;
import java.util.function.*;
/** Owns actual cursor overlay rendering, press appearance, visibility and the auto-hide callback. */
public final class AndroidMirrorCursorRenderer {
    private final AndroidProjectionResources resources;
    private final Supplier<Handler> handler;
    private final BooleanSupplier shuttingDown,gestureActive;
    private final IntSupplier mode,width,height;
    private final Supplier<float[]> pointer;
    private final BiFunction<Long,Boolean,Long> hideDelay;
    private volatile boolean visible,lastDrawnPress;
    private volatile long lastError,lastMove;
    public AndroidMirrorCursorRenderer(AndroidProjectionResources resources,Supplier<Handler> handler,BooleanSupplier shutdown,BooleanSupplier gestureActive,
            IntSupplier mode,IntSupplier width,IntSupplier height,Supplier<float[]> pointer,BiFunction<Long,Boolean,Long> hideDelay){
        this.resources=resources;this.handler=handler;this.shuttingDown=shutdown;this.gestureActive=gestureActive;this.mode=mode;this.width=width;this.height=height;this.pointer=pointer;this.hideDelay=hideDelay;
    }
    public boolean visible(){return visible;}
    public void cancelHide(){Handler h=handler.get();if(h!=null)try{h.removeCallbacks(autoHide);}catch(Throwable ignored){}}
    public void clearVisibility(){visible=false;}
    private final Runnable autoHide=new Runnable(){
        public void run(){
            if(shuttingDown.getAsBoolean()||mode.getAsInt()!=1||resources.getMirCursorWrapSc()==null)return;
            long delay=hideDelay.apply(SystemClock.uptimeMillis()-lastMove,gestureActive.getAsBoolean());
            if(delay==0L){float[] pos=pointer.get();render(pos[0],pos[1],false,false);}
            else{Handler h=handler.get();if(h!=null)h.postDelayed(this,delay);}
        }
    };
    public void init(Class<?> scCls,Class<?> bCls,float x,float y) {
        try {
            resources.prepareMirrorCursor(scCls,bCls);
            visible = false;
            lastDrawnPress = false;
            drawMirrorCursorBitmap(false);
            render(x,y, false, false);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    private void drawMirrorCursorBitmap(boolean pressing) {
        Surface surf = resources.getMirCursorSurf();
        if (surf == null || !surf.isValid()) return;
        Canvas c = null;
        try {
            c = surf.lockCanvas(null);
            c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
            if (pressing) {
                Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
                ring.setColor(0xAA38BDF8);
                ring.setStyle(Paint.Style.STROKE);
                ring.setStrokeWidth(2.6f);
                c.drawCircle(7f, 5f, 9f, ring);
            }
            Path arrow = new Path();
            arrow.moveTo(6f, 4f);
            arrow.lineTo(6f, 34f);
            arrow.lineTo(13.5f, 26.5f);
            arrow.lineTo(19f, 38f);
            arrow.lineTo(23.5f, 36f);
            arrow.lineTo(18f, 24.5f);
            arrow.lineTo(28f, 24.5f);
            arrow.close();

            Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
            fill.setColor(0xFF0F172A);
            fill.setStyle(Paint.Style.FILL);
            Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            stroke.setColor(Color.WHITE);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(2.8f);
            stroke.setStrokeJoin(Paint.Join.ROUND);

            c.drawPath(arrow, fill);
            c.drawPath(arrow, stroke);
            lastDrawnPress = pressing;
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { surf.unlockCanvasAndPost(c); } catch (Throwable ignored) {}
            }
        }
    }

    public void render(float cx, float cy, boolean pressing, boolean show) {
        Object wrapSc = resources.getMirCursorWrapSc();
        Object curSc = resources.getMirCursorSc();
        if (mode.getAsInt() != 1 || curSc == null || wrapSc == null) return;
        Object tx = null;
        try {
            if (show && pressing != lastDrawnPress) {
                drawMirrorCursorBitmap(pressing);
            }
            float curScale = Math.max(0.8f, Math.min(2.2f, Math.min(width.getAsInt(), height.getAsInt()) / 1440f));
            tx = AndroidSurfaceTransactions.newSurfaceTx();
            AndroidSurfaceTransactions.setLayer(tx, wrapSc, 100);
            AndroidSurfaceTransactions.setMatrix(tx, wrapSc, curScale, 0f, 0f, curScale);
            AndroidSurfaceTransactions.setPosition(tx, wrapSc, cx - 6f * curScale, cy - 4f * curScale);
            AndroidSurfaceTransactions.setAlpha(tx, wrapSc, show ? 1.0f : 0.0f);
            AndroidSurfaceTransactions.setLayer(tx, curSc, 0);
            AndroidSurfaceTransactions.setWindowCrop(tx, curSc, 48, 48);
            AndroidSurfaceTransactions.setPosition(tx, curSc, 0f, 0f);
            AndroidSurfaceTransactions.setAlpha(tx, curSc, show ? 1.0f : 0.0f);
            if (show) {
                AndroidSurfaceTransactions.show(tx, curSc);
                AndroidSurfaceTransactions.show(tx, wrapSc);
                visible = true;
                lastMove = SystemClock.uptimeMillis();
                scheduleMirCursorAutoHide();
            } else {
                try {
                    AndroidSurfaceTransactions.hide(tx, wrapSc);
                } catch (Throwable ignored) {}
                visible = false;
            }
            AndroidSurfaceTransactions.apply(tx);
        } catch (Throwable t) {
            long now = SystemClock.uptimeMillis();
            if (now - lastError > 1000L) {
                lastError = now;
                System.out.println("EXTBRIDGE_MIR_CUR_ERR " + t);
                t.printStackTrace(System.out);
                System.out.flush();
            }
        } finally {
            AndroidSurfaceTransactions.closeSurfaceTx(tx);
        }
    }

    private void scheduleMirCursorAutoHide() {
        if (handler.get() == null || shuttingDown.getAsBoolean()) return;
        handler.get().removeCallbacks(autoHide);
        handler.get().postDelayed(autoHide, 8000L);
    }
}
