package com.extbridge.helper.sky0458.controller.components;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import com.extbridge.helper.sky0458.controller.components.HyperUi;
public final class MiniIconView extends View {
    public static final int KIND_WIFI = 1;
    public static final int KIND_BT = 2;
    public static final int KIND_VOLUME = 3;
    public static final int KIND_AIRPLANE = 4;
    public static final int KIND_BATTERY_SAVER = 5;
    public static final int KIND_DISPLAY_SWITCH = 6;
    public static final int KIND_TOUCHPAD = 7;

    private final int mKind;
    private final Paint mP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mArcRect = new RectF();
    private final Path mPath = new Path();
    private int mColor;
    private int mVolLevel = 2; // 0=mute, 1=low, 2=high
    private boolean mActiveState = true;

    public MiniIconView(Context ctx, int kind, int color) {
        super(ctx);
        mKind = kind;
        mColor = color;
    }

    public void setTint(int c) {
        if (mColor != c) { mColor = c; invalidate(); }
    }

    public void setVolumeLevel(int lvl) {
        if (mVolLevel != lvl) { mVolLevel = lvl; invalidate(); }
    }

    public void setActiveState(boolean a) {
        if (mActiveState != a) { mActiveState = a; invalidate(); }
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth() - getPaddingLeft() - getPaddingRight();
        float h = getHeight() - getPaddingTop() - getPaddingBottom();
        if (w <= 0 || h <= 0) return;
        c.save();
        c.translate(getPaddingLeft(), getPaddingTop());

        mP.setColor(mActiveState ? mColor : (mColor & 0x66FFFFFF));
        mP.setStrokeCap(Paint.Cap.ROUND);
        mP.setStrokeJoin(Paint.Join.ROUND);

        float cx = w * 0.5f;
        float cy = h * 0.5f;
        float s = Math.min(w, h);

        if (mKind == KIND_WIFI) {
            mP.setStyle(Paint.Style.STROKE);
            mP.setStrokeWidth(Math.max(1.8f, s * 0.11f));
            float oy = h * 0.80f;
            mArcRect.set(cx - s * 0.44f, oy - s * 0.62f, cx + s * 0.44f, oy + s * 0.26f);
            c.drawArc(mArcRect, -135, 90, false, mP);
            mArcRect.set(cx - s * 0.28f, oy - s * 0.40f, cx + s * 0.28f, oy + s * 0.16f);
            c.drawArc(mArcRect, -135, 90, false, mP);
            mP.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, oy - s * 0.04f, Math.max(1.5f, s * 0.09f), mP);
            if (!mActiveState) {
                mP.setColor(mColor);
                mP.setStyle(Paint.Style.STROKE);
                c.drawLine(w * 0.18f, h * 0.18f, w * 0.82f, h * 0.82f, mP);
            }
        } else if (mKind == KIND_BT) {
            mP.setStyle(Paint.Style.STROKE);
            mP.setStrokeWidth(Math.max(1.7f, s * 0.10f));
            mPath.reset();
            mPath.moveTo(cx - s * 0.16f, cy - s * 0.20f);
            mPath.lineTo(cx + s * 0.18f, cy + s * 0.16f);
            mPath.lineTo(cx, cy + s * 0.36f);
            mPath.lineTo(cx, cy - s * 0.36f);
            mPath.lineTo(cx + s * 0.18f, cy - s * 0.16f);
            mPath.lineTo(cx - s * 0.16f, cy + s * 0.20f);
            c.drawPath(mPath, mP);
        } else if (mKind == KIND_VOLUME) {
            mP.setColor(mColor);
            mP.setStyle(Paint.Style.FILL);
            mPath.reset();
            mPath.moveTo(w * 0.14f, h * 0.38f);
            mPath.lineTo(w * 0.32f, h * 0.38f);
            mPath.lineTo(w * 0.54f, h * 0.20f);
            mPath.lineTo(w * 0.54f, h * 0.80f);
            mPath.lineTo(w * 0.32f, h * 0.62f);
            mPath.lineTo(w * 0.14f, h * 0.62f);
            mPath.close();
            c.drawPath(mPath, mP);

            mP.setStyle(Paint.Style.STROKE);
            mP.setStrokeWidth(Math.max(1.6f, s * 0.10f));
            if (mVolLevel <= 0) {
                c.drawLine(w * 0.64f, h * 0.36f, w * 0.86f, h * 0.64f, mP);
                c.drawLine(w * 0.86f, h * 0.36f, w * 0.64f, h * 0.64f, mP);
            } else {
                mArcRect.set(w * 0.50f, h * 0.32f, w * 0.72f, h * 0.68f);
                c.drawArc(mArcRect, -50, 100, false, mP);
                if (mVolLevel >= 2) {
                    mArcRect.set(w * 0.52f, h * 0.18f, w * 0.88f, h * 0.82f);
                    c.drawArc(mArcRect, -52, 104, false, mP);
                }
            }
        } else if (mKind == KIND_AIRPLANE) {
            mP.setStyle(Paint.Style.STROKE);
            mP.setStrokeWidth(Math.max(1.8f, s * 0.10f));
            c.drawLine(w * 0.15f, cy, w * 0.85f, cy, mP);
            c.drawLine(w * 0.42f, h * 0.16f, w * 0.56f, cy, mP);
            c.drawLine(w * 0.42f, h * 0.84f, w * 0.56f, cy, mP);
            c.drawLine(w * 0.18f, h * 0.34f, w * 0.26f, cy, mP);
            c.drawLine(w * 0.18f, h * 0.66f, w * 0.26f, cy, mP);
        } else if (mKind == KIND_BATTERY_SAVER) {
            mP.setStyle(Paint.Style.STROKE);
            mP.setStrokeWidth(Math.max(1.7f, s * 0.10f));
            mArcRect.set(w * 0.16f, h * 0.26f, w * 0.82f, h * 0.74f);
            c.drawRoundRect(mArcRect, s * 0.1f, s * 0.1f, mP);
            c.drawLine(w * 0.85f, h * 0.40f, w * 0.85f, h * 0.60f, mP);
            c.drawLine(w * 0.38f, h * 0.50f, w * 0.60f, h * 0.50f, mP);
            c.drawLine(w * 0.49f, h * 0.38f, w * 0.49f, h * 0.62f, mP);
        } else if (mKind == KIND_DISPLAY_SWITCH) {
            mP.setStyle(Paint.Style.STROKE);
            mP.setStrokeWidth(Math.max(1.7f, s * 0.10f));
            mArcRect.set(w * 0.14f, h * 0.20f, w * 0.86f, h * 0.68f);
            c.drawRoundRect(mArcRect, s * 0.1f, s * 0.1f, mP);
            c.drawLine(w * 0.34f, h * 0.82f, w * 0.66f, h * 0.82f, mP);
            c.drawLine(cx, h * 0.68f, cx, h * 0.82f, mP);
        } else if (mKind == KIND_TOUCHPAD) {
            mP.setStyle(Paint.Style.STROKE);
            mP.setStrokeWidth(Math.max(1.7f, s * 0.10f));
            mArcRect.set(w * 0.16f, h * 0.18f, w * 0.84f, h * 0.82f);
            c.drawRoundRect(mArcRect, s * 0.12f, s * 0.12f, mP);
            c.drawLine(w * 0.16f, h * 0.64f, w * 0.84f, h * 0.64f, mP);
            c.drawLine(cx, h * 0.64f, cx, h * 0.82f, mP);
        }
        c.restore();
    }
}
