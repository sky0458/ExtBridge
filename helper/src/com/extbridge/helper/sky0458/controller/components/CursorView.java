package com.extbridge.helper.sky0458.controller.components;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import com.extbridge.helper.sky0458.controller.components.HyperUi;
public final class CursorView extends View {
    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mArrow = new Path();
    private boolean mPressing = false;

    public CursorView(Context ctx) {
        super(ctx);
        mFill.setColor(0xFF0F172A);
        mFill.setStyle(Paint.Style.FILL);
        mStroke.setColor(Color.WHITE);
        mStroke.setStyle(Paint.Style.STROKE);
        mStroke.setStrokeWidth(2.6f);
        mStroke.setStrokeJoin(Paint.Join.ROUND);

        mRing.setColor(0x9938BDF8);
        mRing.setStyle(Paint.Style.STROKE);
        mRing.setStrokeWidth(2.5f);

        mArrow.moveTo(6f, 4f);
        mArrow.lineTo(6f, 34f);
        mArrow.lineTo(13.5f, 26.5f);
        mArrow.lineTo(19f, 38f);
        mArrow.lineTo(23.5f, 36f);
        mArrow.lineTo(18f, 24.5f);
        mArrow.lineTo(28f, 24.5f);
        mArrow.close();
    }

    public void setPressing(boolean p) {
        if (mPressing != p) {
            mPressing = p;
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (mPressing) {
            canvas.drawCircle(6f, 6f, 10f, mRing);
        }
        canvas.drawPath(mArrow, mFill);
        canvas.drawPath(mArrow, mStroke);
    }
}
