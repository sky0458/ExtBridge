package com.extbridge.helper.sky0458.model;
/** Live view source, supplied only by the running Helper overlay controller. */
public interface MirrorWingSource<C>{
    MirrorWingState state();
    boolean draw(C canvas,boolean right,int width,int height,int dstW,int dstH);
}
