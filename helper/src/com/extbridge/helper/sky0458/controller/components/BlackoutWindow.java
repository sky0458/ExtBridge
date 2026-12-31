package com.extbridge.helper.sky0458.controller.components;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.util.function.Supplier;

/** Main-screen window ownership, original gesture/hint timing and permission fallback.
 * This controller creates only the existing user-requested blackout view. */
public final class BlackoutWindow {
    private final Context context;
    private final Supplier<Context> accessibility;
    private final Supplier<DisplayManager> displayManager;
    private final Supplier<Handler> handler;
    private final Runnable restore;
    public BlackoutWindow(Context context,Supplier<Context> accessibility,Supplier<DisplayManager> displayManager,Supplier<Handler> handler,Runnable restore){
        this.context=context;this.accessibility=accessibility;this.displayManager=displayManager;this.handler=handler;this.restore=restore;
    }
    private FrameLayout mBlackoutView;
    private WindowManager mBlackoutWm;
    private Runnable mBlackoutHideHintTask;
    private long mLastBlackoutTapMs = 0L;
    public boolean present(){return mBlackoutView!=null;}
    private static int dp(Context ctx,float dpVal){
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,dpVal,ctx.getResources().getDisplayMetrics()));
    }

    public boolean attach() {
        if (mBlackoutView != null) return true;
        try {
            Display disp0 = (displayManager.get() != null) ? displayManager.get().getDisplay(Display.DEFAULT_DISPLAY) : null;
            if (disp0 == null) return false;
            Context a11y = accessibility.get();
            int type;
            Context ctx0;
            if (a11y != null) {
                type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
                ctx0 = a11y.createDisplayContext(disp0);
            } else if (Settings.canDrawOverlays(context)) {
                type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                ctx0 = context.createDisplayContext(disp0);
            } else {
                return false;
            }
            WindowManager wm0 = (WindowManager) ctx0.getSystemService(Context.WINDOW_SERVICE);
            if (wm0 == null && a11y != null) wm0 = (WindowManager) a11y.getSystemService(Context.WINDOW_SERVICE);
            if (wm0 == null) wm0 = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            if (wm0 == null) return false;

            final FrameLayout root = new FrameLayout(ctx0);
            root.setBackgroundColor(Color.BLACK);
            root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

            final TextView hint = new TextView(ctx0);
            hint.setText("主屏已进入省电黑屏（最低亮度）\n双击屏幕任意位置 · 或锁屏再解锁立即恢复");
            hint.setTextColor(0x99FFFFFF);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            hint.setGravity(Gravity.CENTER);
            hint.setLineSpacing(dp(ctx0, 4), 1f);
            hint.setPadding(dp(ctx0, 24), dp(ctx0, 16), dp(ctx0, 24), dp(ctx0, 16));
            FrameLayout.LayoutParams hLp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
            root.addView(hint, hLp);

            if (mBlackoutHideHintTask != null && handler.get() != null) {
                handler.get().removeCallbacks(mBlackoutHideHintTask);
            }
            mBlackoutHideHintTask = () -> {
                if (hint.getParent() != null) hint.setVisibility(View.GONE);
            };
            mLastBlackoutTapMs = 0L;
            root.setOnTouchListener((v, ev) -> {
                if (ev != null && ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    long now = SystemClock.uptimeMillis();
                    if (now - mLastBlackoutTapMs <= 450L) {
                        if (handler.get() != null && mBlackoutHideHintTask != null) {
                            handler.get().removeCallbacks(mBlackoutHideHintTask);
                        }
                        restore.run();
                        return true;
                    }
                    mLastBlackoutTapMs = now;
                    hint.setVisibility(View.VISIBLE);
                    if (handler.get() != null && mBlackoutHideHintTask != null) {
                        handler.get().removeCallbacks(mBlackoutHideHintTask);
                        handler.get().postDelayed(mBlackoutHideHintTask, 2600L);
                    }
                    return true;
                }
                return true;
            });
            if (handler.get() != null) handler.get().postDelayed(mBlackoutHideHintTask, 3200L);

            int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    type, flags, PixelFormat.OPAQUE);
            lp.gravity = Gravity.TOP | Gravity.START;
            if (Build.VERSION.SDK_INT >= 28) {
                lp.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
            lp.setTitle("ExtBlackout");
            wm0.addView(root, lp);
            mBlackoutView = root;
            mBlackoutWm = wm0;
            return true;
        } catch (Throwable t) {
            if (handler.get() != null && mBlackoutHideHintTask != null) {
                handler.get().removeCallbacks(mBlackoutHideHintTask);
            }
            mBlackoutHideHintTask = null;
            t.printStackTrace();
            return false;
        }
    }

    public void remove() {
        if (handler.get() != null && mBlackoutHideHintTask != null) {
            handler.get().removeCallbacks(mBlackoutHideHintTask);
        }
        mBlackoutHideHintTask = null;
        if (mBlackoutView != null && mBlackoutWm != null) {
            try { mBlackoutWm.removeViewImmediate(mBlackoutView); } catch (Throwable ignored) {}
        }
        mBlackoutView = null;
        mBlackoutWm = null;
    }

}
