package com.extbridge.helper.sky0458.controller.components;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.protocol.LegacyUiModes;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
/** Real DeX transition/split-animation controller; owns divider animator, snapshot cards and old callbacks. */
public final class DesktopTransitionViews{
    public interface Host{
        Context context();Context externalContext();PackageManager packageManager();Handler handler();
        StageTransitionView stage();FrameLayout dividerRoot();TextView dividerPill();
        int overlayW();int overlayH();LegacyStatusRecord status();boolean launcherHome();
        void forceWindowStage(boolean force);void poll();void safeBg(Runnable r);void safePost(Runnable r);
        void positionDivider(float ratio,boolean dragging);
        Rect fullStageRect();Rect splitRect(int slot,float ratio);
        View dockSlot(String pkg);RectF dockIcon(View preferred,String pkg);void bounce(String pkg,View fallback,boolean downward);
        Drawable cloneDrawable(Drawable d);Drawable icon(PackageManager pm,String pkg);String label(PackageManager pm,String pkg);
        LegacySnapshotRecord<Bitmap,Rect> snapshot(int tid,String pkg,boolean live);
        boolean minimize(int tid,String pkg);void relaunch();boolean exitSplit();List<LegacyTaskRecord> tasks();
        boolean switchTask(int tid,String pkg);LegacySplitRecord split(int act,int arg,String pkg,String cls);
        boolean ratio(int value);boolean swap();
    }
    private final Host host;
    public DesktopTransitionViews(Host host){this.host=host;}
    private ValueAnimator mSplitDividerAnimator;
    private float mDisplayedSplitRatio=.50f;
    public boolean dividerAnimating(){return mSplitDividerAnimator!=null&&mSplitDividerAnimator.isRunning();}
    public void setDisplayedRatio(float r){mDisplayedSplitRatio=r;}
    public void cancelDividerAnimation(){if(mSplitDividerAnimator!=null){mSplitDividerAnimator.cancel();mSplitDividerAnimator=null;}}
    private static int dp(Context ctx,float v){return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,v,ctx.getResources().getDisplayMetrics()));}
    private void beginWindowOverlayStage() {
        host.forceWindowStage(true);
    }

    private void endWindowOverlayStage() {
        host.forceWindowStage(false);
    }

    private StageTransitionView.CardSpec buildCardSpec(
            String pkg,
            LegacySnapshotRecord<Bitmap,Rect> snap,
            Rect startR,
            Rect endR) {
        StageTransitionView.CardSpec spec = new StageTransitionView.CardSpec();
        if (snap != null && snap.bitmap != null) {
            spec.snapshot = snap.bitmap;
            spec.ownSnapshot = snap.ownBitmap;
        }
        if (pkg != null && !pkg.isEmpty() && !"com.extbridge.helper.sky0458".equals(pkg)) {
            PackageManager pm = host.packageManager();
            spec.icon = host.icon(pm, pkg);
            spec.label = host.label(pm, pkg);
        } else {
            spec.label = "扩展桌面";
        }
        spec.setRects(startR, endR);
        return spec;
    }

    private static void recycleUnusedCard(StageTransitionView.CardSpec c) {
        if (c != null && c.ownSnapshot && c.snapshot != null && !c.snapshot.isRecycled()) {
            try { c.snapshot.recycle(); } catch (Throwable ignored) {}
        }
        if (c != null) c.snapshot = null;
    }

    public void performMinimizeTaskAnimated(View slotView, LegacyTaskRecord t, String label, Drawable icon) {
        if (host.stage() == null || host.externalContext() == null || t == null) {
            host.safeBg(() -> {
                host.minimize(t != null ? t.taskId : -1, t != null ? t.pkg : null);
                host.safePost(host::poll);
            });
            return;
        }
        final RectF dockIconRect = host.dockIcon(slotView, t.pkg);
        final Rect fullRect = host.fullStageRect();
        final Drawable animIcon = icon != null ? host.cloneDrawable(icon) : host.icon(host.packageManager(), t.pkg);
        final String animLabel = (label != null && !label.isEmpty()) ? label : host.label(host.packageManager(), t.pkg);

        host.safeBg(() -> {
            LegacySnapshotRecord<Bitmap,Rect> snap = host.snapshot(t.taskId, t.pkg, true);
            Rect startBounds = (snap != null && snap.bounds != null && snap.bounds.width() > 60)
                    ? snap.bounds : fullRect;

            StageTransitionView.CardSpec card = new StageTransitionView.CardSpec();
            if (snap != null && snap.bitmap != null) {
                card.snapshot = snap.bitmap;
                card.ownSnapshot = snap.ownBitmap;
            }
            card.icon = animIcon;
            card.label = animLabel;
            card.startRect.set(startBounds);
            card.endRect.set(dockIconRect);

            CountDownLatch frame0Latch = new CountDownLatch(1);
            host.safePost(() -> {
                StageTransitionView anim = host.stage();
                if (anim == null || !anim.isAttachedToWindow() || host.externalContext() == null) {
                    recycleUnusedCard(card);
                    frame0Latch.countDown();
                    return;
                }
                beginWindowOverlayStage();
                anim.playMinimizeToDock(
                        card,
                        () -> host.bounce(t.pkg, slotView, true),
                        () -> {
                            endWindowOverlayStage();
                            host.poll();
                        });
                frame0Latch.countDown();
            });
            try { frame0Latch.await(45L, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}

            host.minimize(t.taskId, t.pkg);
            host.handler().postDelayed(host::poll, 260L);
        });
    }

    public void performHomeButtonAnimated(View homeBtn) {
        LegacyStatusRecord st = host.status();
        boolean canAnimMinimize = host.stage() != null && host.externalContext() != null
                && !host.launcherHome()
                && st != null && st.connected && st.mirrorMode == LegacyUiModes.MIRROR_MODE_DEX;
        if (!canAnimMinimize) {
            host.safeBg(() -> {
                host.relaunch();
                host.safePost(host::poll);
            });
            return;
        }
        if (st.splitActive == 1) {
            boolean singleEmpty = ((st.splitSlot0Pkg == null || st.splitSlot0Pkg.isEmpty())
                    != (st.splitSlot1Pkg == null || st.splitSlot1Pkg.isEmpty()));
            if (!singleEmpty) {
                performExitSplitToHomeAnimated(homeBtn);
                return;
            }
            host.safeBg(() -> {
                host.relaunch();
                host.safePost(host::poll);
            });
            return;
        }

        host.safeBg(() -> {
            List<LegacyTaskRecord> tasks = host.tasks();
            LegacyTaskRecord topExt = null;
            if (tasks != null) {
                for (LegacyTaskRecord te : tasks) {
                    if (te != null && te.isTopExt() && !"com.extbridge.helper.sky0458".equals(te.pkg)) {
                        topExt = te;
                        break;
                    }
                }
            }
            if (topExt == null) {
                host.relaunch();
                host.safePost(host::poll);
                return;
            }
            final LegacyTaskRecord target = topExt;
            PackageManager pm = host.packageManager();
            final Drawable icon = host.icon(pm, target.pkg);
            final String label = host.label(pm, target.pkg);
            host.safePost(() -> performMinimizeTaskAnimated(host.dockSlot(target.pkg) != null
                    ? host.dockSlot(target.pkg) : homeBtn, target, label, icon));
        });
    }

    public void performExitSplitToHomeAnimated(View anchorBtn) {
        Context extCtx = host.externalContext();
        if (host.stage() == null || extCtx == null) {
            host.safeBg(() -> {
                host.relaunch();
                host.safePost(host::poll);
            });
            return;
        }
        final int cornerStart = dp(extCtx, 10);
        final int cornerEnd = dp(extCtx, 9);
        final RectF anchorRect = host.dockIcon(anchorBtn, null);
        final Rect fullRect = host.fullStageRect();
        final String p0 = host.status() != null ? host.status().splitSlot0Pkg : "";
        final String p1 = host.status() != null ? host.status().splitSlot1Pkg : "";
        final float ratio = mDisplayedSplitRatio;

        host.safeBg(() -> {
            LegacySnapshotRecord<Bitmap,Rect> s0 = !TextUtils.isEmpty(p0)
                    ? host.snapshot(-1, p0, true) : null;
            LegacySnapshotRecord<Bitmap,Rect> s1 = !TextUtils.isEmpty(p1)
                    ? host.snapshot(-1, p1, true) : null;
            Rect r0 = (s0 != null && s0.bounds != null) ? s0.bounds : host.splitRect(0, ratio);
            Rect r1 = (s1 != null && s1.bounds != null) ? s1.bounds : host.splitRect(1, ratio);

            StageTransitionView.CardSpec c0 = !TextUtils.isEmpty(p0)
                    ? buildCardSpec(p0, s0, r0, new Rect(Math.round(anchorRect.left), Math.round(anchorRect.top),
                            Math.round(anchorRect.right), Math.round(anchorRect.bottom)))
                    : null;
            StageTransitionView.CardSpec c1 = !TextUtils.isEmpty(p1)
                    ? buildCardSpec(p1, s1, r1, new Rect(Math.round(anchorRect.left), Math.round(anchorRect.top),
                            Math.round(anchorRect.right), Math.round(anchorRect.bottom)))
                    : null;
            if (c0 != null) {
                c0.mode = StageTransitionView.MODE_MINIMIZE_TO_ICON;
                c0.startCornerPx = cornerStart;
                c0.endCornerPx = cornerEnd;
            }
            if (c1 != null) {
                c1.mode = StageTransitionView.MODE_MINIMIZE_TO_ICON;
                c1.startCornerPx = cornerStart;
                c1.endCornerPx = cornerEnd;
            }
            final StageTransitionView.CardSpec fc0 = c0 != null ? c0 : buildCardSpec(null, null, fullRect, fullRect);
            final StageTransitionView.CardSpec fc1 = c1;
            CountDownLatch latch = new CountDownLatch(1);
            host.safePost(() -> {
                StageTransitionView anim = host.stage();
                if (anim == null || !anim.isAttachedToWindow() || host.externalContext() == null) {
                    recycleUnusedCard(fc0);
                    recycleUnusedCard(fc1);
                    latch.countDown();
                    return;
                }
                beginWindowOverlayStage();
                anim.playSplitTransition(fc0, fc1, host.overlayH() > host.overlayW(), 250L, false, () -> {
                    endWindowOverlayStage();
                    host.poll();
                });
                anim.notifyBackendReady(anim.getActiveToken());
                latch.countDown();
            });
            try { latch.await(45L, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}
            host.relaunch();
            host.handler().postDelayed(host::poll, 260L);
        });
    }

    public void performRestoreTaskAnimated(View slotView, LegacyTaskRecord t, String label, Drawable icon) {
        if (host.stage() == null || host.externalContext() == null || t == null) {
            host.safeBg(() -> {
                host.switchTask(t != null ? t.taskId : -1, t != null ? t.pkg : null);
                host.safePost(host::poll);
            });
            return;
        }
        host.bounce(t.pkg, slotView, false);
        final RectF dockIconRect = host.dockIcon(slotView, t.pkg);
        LegacyStatusRecord st = host.status();
        int splitTargetSlot = -1;
        if (st != null && st.splitActive == 1 && t.pkg != null && !"com.extbridge.helper.sky0458".equals(t.pkg)) {
            if (t.pkg.equals(st.splitSlot0Pkg)) splitTargetSlot = 0;
            else if (t.pkg.equals(st.splitSlot1Pkg)) splitTargetSlot = 1;
            else if (TextUtils.isEmpty(st.splitSlot0Pkg)) splitTargetSlot = 0;
            else if (TextUtils.isEmpty(st.splitSlot1Pkg)) splitTargetSlot = 1;
        }
        final boolean targetIsSplit = (splitTargetSlot >= 0);
        final Rect targetRect = targetIsSplit
                ? host.splitRect(splitTargetSlot, mDisplayedSplitRatio)
                : host.fullStageRect();
        final Drawable animIcon = icon != null ? host.cloneDrawable(icon) : host.icon(host.packageManager(), t.pkg);
        final String animLabel = (label != null && !label.isEmpty()) ? label : host.label(host.packageManager(), t.pkg);

        host.safeBg(() -> {
            LegacySnapshotRecord<Bitmap,Rect> snap = host.snapshot(t.taskId, t.pkg, false);
            StageTransitionView.CardSpec card = new StageTransitionView.CardSpec();
            if (snap != null && snap.bitmap != null) {
                card.snapshot = snap.bitmap;
                card.ownSnapshot = snap.ownBitmap;
            }
            card.icon = animIcon;
            card.label = animLabel;
            card.startRect.set(dockIconRect);
            card.endRect.set(targetRect);

            final int[] tokenBox = {-1};
            CountDownLatch latch = new CountDownLatch(1);
            host.safePost(() -> {
                StageTransitionView anim = host.stage();
                if (anim == null || !anim.isAttachedToWindow() || host.externalContext() == null) {
                    recycleUnusedCard(card);
                    latch.countDown();
                    return;
                }
                beginWindowOverlayStage();
                anim.playRestoreFromDock(card, targetIsSplit, () -> {
                    endWindowOverlayStage();
                    host.poll();
                });
                tokenBox[0] = anim.getActiveToken();
                latch.countDown();
            });
            try { latch.await(45L, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}

            host.switchTask(t.taskId, t.pkg);
            StageTransitionView animNow = host.stage();
            if (animNow != null && tokenBox[0] > 0) animNow.notifyBackendReady(tokenBox[0]);
            host.handler().postDelayed(host::poll, 180L);
        });
    }

    private void animateSplitDividerTo(float targetRatio, long durationMs) {
        if (mSplitDividerAnimator != null) {
            mSplitDividerAnimator.cancel();
            mSplitDividerAnimator = null;
        }
        float startRatio = mDisplayedSplitRatio;
        float clamped = Math.max(0.25f, Math.min(0.75f, targetRatio));
        if (Math.abs(clamped - startRatio) < 0.005f || host.dividerRoot() == null) {
            host.positionDivider(clamped, false);
            return;
        }
        ValueAnimator va = ValueAnimator.ofFloat(startRatio, clamped);
        va.setDuration(durationMs);
        va.setInterpolator(new PathInterpolator(0.20f, 0.96f, 0.28f, 1.0f));
        va.addUpdateListener(anim -> host.positionDivider((float) anim.getAnimatedValue(), false));
        mSplitDividerAnimator = va;
        va.start();
    }

    public void performEnterOrAssignSplitAnimated(int action, int slotHint, int taskId, String pkg, String cls) {
        Context extCtx = host.externalContext();
        if (host.stage() == null || extCtx == null) {
            host.safeBg(() -> {
                LegacySplitRecord sr = host.split(action, taskId, pkg, cls);
                host.safePost(() -> {
                    if (action == LegacyUiModes.SPLIT_TOGGLE_QUICK && !sr.ok) {
                        Toast.makeText(host.context(),
                                "请先打开应用，或在桌面长按/右键图标选择「分屏：放入左/右屏」",
                                Toast.LENGTH_LONG).show();
                    }
                    host.poll();
                });
            });
            return;
        }

        final int dp16 = dp(extCtx, 16);
        final int dp8 = dp(extCtx, 8);
        final boolean portrait = host.overlayH() > host.overlayW();
        final Rect fullRect = host.fullStageRect();
        final LegacyStatusRecord preSt = host.status();
        final boolean wasSplit = (preSt != null && preSt.splitActive == 1);
        final float curRatio = (preSt != null && preSt.splitRatioPct > 0) ? (preSt.splitRatioPct / 100f) : 0.50f;
        final String preSlot0 = (preSt != null && preSt.splitSlot0Pkg != null) ? preSt.splitSlot0Pkg : "";
        final String preSlot1 = (preSt != null && preSt.splitSlot1Pkg != null) ? preSt.splitSlot1Pkg : "";

        host.safeBg(() -> {
            // 1. Capture pre-transition snapshot(s) BEFORE split changes WM bounds so there is zero black resize flash
            String topVisiblePkg = "";
            int topVisibleTid = -1;
            String secondCandPkg = "";
            int secondCandTid = -1;
            List<LegacyTaskRecord> preTasks = host.tasks();
            if (preTasks != null) {
                for (LegacyTaskRecord te : preTasks) {
                    if (te == null || "com.extbridge.helper.sky0458".equals(te.pkg) || "android".equals(te.pkg)) continue;
                    if (TextUtils.isEmpty(topVisiblePkg) && te.isTopExt()) {
                        topVisiblePkg = te.pkg;
                        topVisibleTid = te.taskId;
                    } else if (TextUtils.isEmpty(secondCandPkg)) {
                        secondCandPkg = te.pkg;
                        secondCandTid = te.taskId;
                    }
                }
                if (TextUtils.isEmpty(topVisiblePkg)) {
                    for (LegacyTaskRecord te : preTasks) {
                        if (te == null || "com.extbridge.helper.sky0458".equals(te.pkg) || "android".equals(te.pkg)) continue;
                        topVisiblePkg = te.pkg;
                        topVisibleTid = te.taskId;
                        break;
                    }
                }
            }

            if (action == LegacyUiModes.SPLIT_TOGGLE_QUICK && TextUtils.isEmpty(topVisiblePkg) && TextUtils.isEmpty(secondCandPkg)) {
                host.safePost(() -> Toast.makeText(host.context(),
                        "请先打开应用，或在桌面长按/右键图标选择「分屏：放入左/右屏」",
                        Toast.LENGTH_LONG).show());
                return;
            }

            // Predict resulting slot0 and slot1 before calling splitActionDetailed so Frame 0 covers screen immediately
            String pred0, pred1;
            if (action == LegacyUiModes.SPLIT_TOGGLE_QUICK) {
                pred0 = topVisiblePkg;
                pred1 = secondCandPkg;
            } else if (action == LegacyUiModes.SPLIT_ASSIGN_LEFT_TOP) {
                pred0 = pkg != null ? pkg : "";
                pred1 = (wasSplit && !pred0.equals(preSlot1)) ? preSlot1 : "";
            } else {
                pred1 = pkg != null ? pkg : "";
                pred0 = (wasSplit && !pred1.equals(preSlot0)) ? preSlot0 : "";
            }

            LegacySnapshotRecord<Bitmap,Rect> snap0 = null;
            if (!TextUtils.isEmpty(pred0)) {
                boolean isLive0 = pred0.equals(topVisiblePkg) || (wasSplit && pred0.equals(preSlot0));
                snap0 = host.snapshot(pred0.equals(topVisiblePkg) ? topVisibleTid : -1, pred0, isLive0);
            }
            LegacySnapshotRecord<Bitmap,Rect> snap1 = null;
            if (!TextUtils.isEmpty(pred1)) {
                boolean isLive1 = pred1.equals(topVisiblePkg) || (wasSplit && pred1.equals(preSlot1));
                snap1 = host.snapshot(pred1.equals(topVisiblePkg) ? topVisibleTid : secondCandTid, pred1, isLive1);
            }

            float targetRatio = Math.max(0.25f, Math.min(0.75f, curRatio));
            Rect end0 = host.splitRect(0, targetRatio);
            Rect end1 = host.splitRect(1, targetRatio);

            Rect start0 = (wasSplit && pred0.equals(preSlot0)) ? host.splitRect(0, curRatio)
                    : ((!TextUtils.isEmpty(pred0) && pred0.equals(topVisiblePkg)) ? fullRect : offsetSlideInRect(end0, portrait, true));
            Rect start1 = (wasSplit && pred1.equals(preSlot1)) ? host.splitRect(1, curRatio)
                    : ((!TextUtils.isEmpty(pred1) && pred1.equals(topVisiblePkg)) ? fullRect : offsetSlideInRect(end1, portrait, false));

            StageTransitionView.CardSpec c0 = buildCardSpec(pred0, snap0, start0, end0);
            c0.startCornerPx = start0.equals(fullRect) ? 0f : dp16;
            c0.endCornerPx = dp8;
            c0.startAlpha = start0.equals(fullRect) || (wasSplit && pred0.equals(preSlot0)) ? 1f : 0.30f;

            StageTransitionView.CardSpec c1 = buildCardSpec(pred1, snap1, start1, end1);
            c1.startCornerPx = start1.equals(fullRect) ? 0f : dp16;
            c1.endCornerPx = dp8;
            c1.startAlpha = start1.equals(fullRect) || (wasSplit && pred1.equals(preSlot1)) ? 1f : 0.30f;

            final int[] tokenBox = {-1};
            CountDownLatch frame0Latch = new CountDownLatch(1);
            host.safePost(() -> {
                StageTransitionView anim = host.stage();
                if (anim == null || !anim.isAttachedToWindow() || host.externalContext() == null) {
                    recycleUnusedCard(c0);
                    recycleUnusedCard(c1);
                    frame0Latch.countDown();
                    return;
                }
                beginWindowOverlayStage();
                anim.playSplitTransition(c0, c1, portrait, 285L, false, () -> {
                    endWindowOverlayStage();
                    host.poll();
                });
                tokenBox[0] = anim.getActiveToken();
                frame0Latch.countDown();
            });
            try { frame0Latch.await(45L, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}

            // 2. Now resize tasks underneath our active StageTransitionView (zero black resize flash!)
            LegacySplitRecord sr = host.split(action, taskId, pkg, cls);
            final int expectedToken = tokenBox[0];
            host.safePost(() -> {
                if (sr.ok && action == LegacyUiModes.SPLIT_TOGGLE_QUICK) {
                    Toast.makeText(host.context(),
                            portrait ? "已开启上下分屏（拖动分割条可调比例）" : "已开启左右分屏（拖动分割条可调比例）",
                            Toast.LENGTH_SHORT).show();
                } else if (!sr.ok && action == LegacyUiModes.SPLIT_TOGGLE_QUICK) {
                    Toast.makeText(host.context(),
                            "请先打开应用，或在桌面长按/右键图标选择「分屏：放入左/右屏」",
                            Toast.LENGTH_LONG).show();
                }
                host.poll();
                // Allow multi-window Activities ~130ms to finish redrawing their new half-bounds before dissolving
                host.handler().postDelayed(() -> {
                    StageTransitionView animNow = host.stage();
                    if (animNow != null && expectedToken > 0) animNow.notifyBackendReady(expectedToken);
                }, 130L);
            });
        });
    }

    private Rect offsetSlideInRect(Rect target, boolean portrait, boolean firstSlot) {
        Context extCtx = host.externalContext();
        int shift = extCtx != null ? dp(extCtx, 56) : 72;
        int insetW = Math.round(target.width() * 0.04f);
        int insetH = Math.round(target.height() * 0.04f);
        Rect r = new Rect(target.left + insetW, target.top + insetH,
                target.right - insetW, target.bottom - insetH);
        if (!portrait) {
            r.offset(firstSlot ? -shift : shift, 0);
        } else {
            r.offset(0, firstSlot ? -shift : shift);
        }
        return r;
    }

    public void performSplitRatioAnimated(int pct, boolean fromDragRelease) {
        int clampedPct = Math.max(25, Math.min(75, pct));
        float oldRatio = mDisplayedSplitRatio;
        float newRatio = clampedPct / 100f;
        if (host.status() != null) host.status().splitRatioPct = clampedPct;

        long dur = fromDragRelease ? 180L : 240L;
        animateSplitDividerTo(newRatio, dur);

        Context extCtx = host.externalContext();
        if (host.stage() == null || extCtx == null || Math.abs(newRatio - oldRatio) < 0.015f || fromDragRelease) {
            host.safeBg(() -> {
                host.ratio(clampedPct);
                host.safePost(() -> {
                    Toast.makeText(host.context(),
                            "分屏比例：" + clampedPct + "% : " + (100 - clampedPct) + "%", Toast.LENGTH_SHORT).show();
                    host.poll();
                });
            });
            return;
        }

        final int dp8 = dp(extCtx, 8);
        final int dp6 = dp(extCtx, 6);
        final String p0 = (host.status() != null && host.status().splitSlot0Pkg != null) ? host.status().splitSlot0Pkg : "";
        final String p1 = (host.status() != null && host.status().splitSlot1Pkg != null) ? host.status().splitSlot1Pkg : "";
        final boolean portrait = host.overlayH() > host.overlayW();
        final Rect old0 = host.splitRect(0, oldRatio);
        final Rect old1 = host.splitRect(1, oldRatio);
        final Rect new0 = host.splitRect(0, newRatio);
        final Rect new1 = host.splitRect(1, newRatio);

        host.safeBg(() -> {
            LegacySnapshotRecord<Bitmap,Rect> s0 = !TextUtils.isEmpty(p0)
                    ? host.snapshot(-1, p0, true) : null;
            LegacySnapshotRecord<Bitmap,Rect> s1 = !TextUtils.isEmpty(p1)
                    ? host.snapshot(-1, p1, true) : null;

            StageTransitionView.CardSpec c0 = buildCardSpec(p0, s0, old0, new0);
            c0.startCornerPx = dp8;
            c0.endCornerPx = dp6;

            StageTransitionView.CardSpec c1 = buildCardSpec(p1, s1, old1, new1);
            c1.startCornerPx = dp8;
            c1.endCornerPx = dp6;

            final int[] tokenBox = {-1};
            CountDownLatch latch = new CountDownLatch(1);
            host.safePost(() -> {
                StageTransitionView anim = host.stage();
                if (anim == null || !anim.isAttachedToWindow() || host.externalContext() == null) {
                    recycleUnusedCard(c0);
                    recycleUnusedCard(c1);
                    latch.countDown();
                    return;
                }
                beginWindowOverlayStage();
                anim.playSplitTransition(c0, c1, portrait, dur, false, () -> {
                    endWindowOverlayStage();
                    host.poll();
                });
                tokenBox[0] = anim.getActiveToken();
                latch.countDown();
            });
            try { latch.await(40L, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}

            host.ratio(clampedPct);
            StageTransitionView animNow = host.stage();
            if (animNow != null && tokenBox[0] > 0) animNow.notifyBackendReady(tokenBox[0]);
            host.safePost(() -> Toast.makeText(host.context(),
                    "分屏比例：" + clampedPct + "% : " + (100 - clampedPct) + "%", Toast.LENGTH_SHORT).show());
        });
    }

    public void performSplitSwapAnimated() {
        Context extCtx = host.externalContext();
        if (host.stage() == null || extCtx == null || host.status() == null) {
            host.safeBg(() -> {
                host.swap();
                host.safePost(host::poll);
            });
            return;
        }
        final int dp8 = dp(extCtx, 8);
        final String p0 = host.status().splitSlot0Pkg != null ? host.status().splitSlot0Pkg : "";
        final String p1 = host.status().splitSlot1Pkg != null ? host.status().splitSlot1Pkg : "";
        final boolean portrait = host.overlayH() > host.overlayW();
        final float ratio = mDisplayedSplitRatio;
        final Rect r0 = host.splitRect(0, ratio);
        final Rect r1 = host.splitRect(1, ratio);

        if (host.dividerPill() != null) {
            host.dividerPill().animate().cancel();
            host.dividerPill().animate()
                    .scaleX(1.16f).scaleY(1.16f).setDuration(130L)
                    .withEndAction(() -> {
                        if (host.dividerPill() != null) {
                            host.dividerPill().animate().scaleX(1f).scaleY(1f).setDuration(170L)
                                    .setInterpolator(new OvershootInterpolator(1.6f)).start();
                        }
                    }).start();
        }

        host.safeBg(() -> {
            LegacySnapshotRecord<Bitmap,Rect> s0 = !TextUtils.isEmpty(p0)
                    ? host.snapshot(-1, p0, true) : null;
            LegacySnapshotRecord<Bitmap,Rect> s1 = !TextUtils.isEmpty(p1)
                    ? host.snapshot(-1, p1, true) : null;

            StageTransitionView.CardSpec cOver = buildCardSpec(p0, s0, r0, r1);
            cOver.mode = StageTransitionView.MODE_SWAP_OVER;
            cOver.startCornerPx = dp8;
            cOver.endCornerPx = dp8;

            StageTransitionView.CardSpec cUnder = buildCardSpec(p1, s1, r1, r0);
            cUnder.mode = StageTransitionView.MODE_SWAP_UNDER;
            cUnder.startCornerPx = dp8;
            cUnder.endCornerPx = dp8;

            final int[] tokenBox = {-1};
            CountDownLatch latch = new CountDownLatch(1);
            host.safePost(() -> {
                StageTransitionView anim = host.stage();
                if (anim == null || !anim.isAttachedToWindow() || host.externalContext() == null) {
                    recycleUnusedCard(cOver);
                    recycleUnusedCard(cUnder);
                    latch.countDown();
                    return;
                }
                beginWindowOverlayStage();
                anim.playSplitTransition(cOver, cUnder, portrait, 300L, true, () -> {
                    endWindowOverlayStage();
                    host.poll();
                });
                tokenBox[0] = anim.getActiveToken();
                latch.countDown();
            });
            try { latch.await(45L, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}

            host.swap();
            StageTransitionView animNow = host.stage();
            if (animNow != null && tokenBox[0] > 0) animNow.notifyBackendReady(tokenBox[0]);
        });
    }

    public void performExitSplitAnimated() {
        if (host.stage() == null || host.externalContext() == null || host.status() == null) {
            host.safeBg(() -> {
                host.exitSplit();
                host.safePost(() -> {
                    Toast.makeText(host.context(), "已退出分屏", Toast.LENGTH_SHORT).show();
                    host.poll();
                });
            });
            return;
        }
        final String p0 = host.status().splitSlot0Pkg != null ? host.status().splitSlot0Pkg : "";
        final String p1 = host.status().splitSlot1Pkg != null ? host.status().splitSlot1Pkg : "";
        final boolean portrait = host.overlayH() > host.overlayW();
        final float ratio = mDisplayedSplitRatio;
        final Rect r0 = host.splitRect(0, ratio);
        final Rect r1 = host.splitRect(1, ratio);
        final Rect fullRect = host.fullStageRect();
        final boolean expandSlot0 = !TextUtils.isEmpty(p0) || TextUtils.isEmpty(p1);

        if (host.dividerRoot() != null && host.dividerRoot().getVisibility() == View.VISIBLE) {
            host.dividerRoot().animate().cancel();
            host.dividerRoot().animate()
                    .alpha(0f).scaleX(0.55f).scaleY(0.55f).setDuration(150L)
                    .withEndAction(() -> {
                        if (host.dividerRoot() != null) {
                            host.dividerRoot().setVisibility(View.GONE);
                            host.dividerRoot().setAlpha(1f);
                            host.dividerRoot().setScaleX(1f);
                            host.dividerRoot().setScaleY(1f);
                        }
                    }).start();
        }

        host.safeBg(() -> {
            LegacySnapshotRecord<Bitmap,Rect> s0 = !TextUtils.isEmpty(p0)
                    ? host.snapshot(-1, p0, true) : null;
            LegacySnapshotRecord<Bitmap,Rect> s1 = !TextUtils.isEmpty(p1)
                    ? host.snapshot(-1, p1, true) : null;

            StageTransitionView.CardSpec expCard;
            StageTransitionView.CardSpec recCard;
            if (expandSlot0) {
                expCard = buildCardSpec(p0, s0, r0, fullRect);
                Rect recEnd = offsetSlideInRect(r1, portrait, false);
                recCard = !TextUtils.isEmpty(p1) ? buildCardSpec(p1, s1, r1, recEnd) : null;
            } else {
                expCard = buildCardSpec(p1, s1, r1, fullRect);
                Rect recEnd = offsetSlideInRect(r0, portrait, true);
                recCard = !TextUtils.isEmpty(p0) ? buildCardSpec(p0, s0, r0, recEnd) : null;
            }

            final int[] tokenBox = {-1};
            CountDownLatch latch = new CountDownLatch(1);
            host.safePost(() -> {
                StageTransitionView anim = host.stage();
                if (anim == null || !anim.isAttachedToWindow() || host.externalContext() == null) {
                    recycleUnusedCard(expCard);
                    recycleUnusedCard(recCard);
                    latch.countDown();
                    return;
                }
                beginWindowOverlayStage();
                anim.playSplitExit(expCard, recCard, () -> {
                    endWindowOverlayStage();
                    host.poll();
                });
                tokenBox[0] = anim.getActiveToken();
                latch.countDown();
            });
            try { latch.await(45L, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}

            host.exitSplit();
            StageTransitionView animNow = host.stage();
            if (animNow != null && tokenBox[0] > 0) animNow.notifyBackendReady(tokenBox[0]);
            host.safePost(() -> Toast.makeText(host.context(), "已退出分屏", Toast.LENGTH_SHORT).show());
        });
    }

}
