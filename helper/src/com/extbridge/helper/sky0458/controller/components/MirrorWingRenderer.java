package com.extbridge.helper.sky0458.controller.components;
import android.graphics.Canvas;
import android.widget.LinearLayout;
/** Exact Android canvas draw and restore operation, separate from wing selection/math. */
public final class MirrorWingRenderer{
    private MirrorWingRenderer(){}
    public static boolean draw(Canvas canvas,LinearLayout root,int ww,int wh,int dstW,int dstH){
        if(root==null||ww<=0||wh<=0)return false;
        int save = canvas.save();
        try {
            canvas.scale(dstW / (float) ww, dstH / (float) wh);
            root.draw(canvas);
            return true;
        } finally {
            canvas.restoreToCount(save);
        }
    }
}
