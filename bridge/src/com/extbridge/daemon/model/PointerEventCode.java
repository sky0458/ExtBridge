package com.extbridge.daemon.model;
/** Android MotionEvent public wire constants, kept neutral for host domain tests. */
public final class PointerEventCode {
    private PointerEventCode(){}
    public static final int ACTION_DOWN=0,ACTION_UP=1,ACTION_MOVE=2,ACTION_CANCEL=3,ACTION_HOVER_MOVE=7,ACTION_SCROLL=8,ACTION_BUTTON_PRESS=11,ACTION_BUTTON_RELEASE=12;
    public static final int BUTTON_PRIMARY=1,BUTTON_SECONDARY=2,BUTTON_TERTIARY=4;
}
