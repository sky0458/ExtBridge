package com.extbridge.helper.sky0458.controller.components;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import com.extbridge.helper.sky0458.controller.components.HyperUi;
public final class QuickTile {
    public final LinearLayout root;
    final LinearLayout box;
    final View leftBtn;
    final View rightBtn;
    final View splitSep;
    final MiniIconView icon;
    final TextView arrow;
    final TextView label;
    final boolean hasArrow;
    final Context ctx;
    boolean active = false;

    public QuickTile(Context ctx, int iconKind, String initialLabel, boolean hasArrow,
              Runnable onToggle, Runnable onMore) {
        this.ctx = ctx;
        this.hasArrow = hasArrow;

        root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 44));
        boxLp.bottomMargin = dp(ctx, 5);
        root.addView(box, boxLp);

        LinearLayout leftWrap = new LinearLayout(ctx);
        leftWrap.setGravity(Gravity.CENTER);
        leftWrap.setOnClickListener(v -> { if (onToggle != null) onToggle.run(); });
        icon = new MiniIconView(ctx, iconKind, Color.WHITE);
        leftWrap.addView(icon, new LinearLayout.LayoutParams(dp(ctx, 18), dp(ctx, 18)));
        box.addView(leftWrap, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        leftBtn = leftWrap;

        if (hasArrow) {
            splitSep = new View(ctx);
            splitSep.setBackgroundColor(0x28FFFFFF);
            box.addView(splitSep, new LinearLayout.LayoutParams(1, LinearLayout.LayoutParams.MATCH_PARENT));

            TextView arr = new TextView(ctx);
            arr.setText("›");
            arr.setTextColor(Color.WHITE);
            arr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
            arr.setGravity(Gravity.CENTER);
            arr.setOnClickListener(v -> { if (onMore != null) onMore.run(); });
            box.addView(arr, new LinearLayout.LayoutParams(dp(ctx, 32), LinearLayout.LayoutParams.MATCH_PARENT));
            arrow = arr;
            rightBtn = arr;
        } else {
            splitSep = null;
            arrow = null;
            rightBtn = null;
        }

        label = new TextView(ctx);
        label.setText(initialLabel);
        label.setTextColor(0xFFE2E8F0);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        root.addView(label, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        setActive(false, initialLabel);
    }

    private final GradientDrawable bg = new GradientDrawable();
    private boolean bgInit = false;

    public void setActive(boolean on, String caption) {
        if (caption != null) label.setText(caption);
        if (bgInit && on == active) return;
        active = on;
        bgInit = true;

        bg.setColor(on ? HyperUi.HYPER_BLUE : HyperUi.TILE_INACTIVE);
        bg.setCornerRadius(dp(ctx, 14));
        bg.setStroke(1, on ? 0x48FFFFFF : 0x1AFFFFFF);
        box.setBackground(bg);

        int fg = Color.WHITE;
        icon.setTint(fg);
        if (arrow != null) arrow.setTextColor(fg);
        if (splitSep != null) splitSep.setBackgroundColor(on ? 0x38FFFFFF : 0x22FFFFFF);
    }
    private static int dp(Context ctx,float value){
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,value,ctx.getResources().getDisplayMetrics()));
    }
}
