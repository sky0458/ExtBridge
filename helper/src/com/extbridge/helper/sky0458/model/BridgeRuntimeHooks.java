package com.extbridge.helper.sky0458.model;
/** Running Android Service lifecycle effects. No Android dependency in the owner of publication state. */
public interface BridgeRuntimeHooks{
    boolean destroyed();
    void refresh();
    void edgeCapture(boolean enter);
    default CapturedMotionSettings captureSettings(){return new CapturedMotionSettings(MirrorOptions.SPEED_MULTS[2],0,0);}
    default void noteCapturedPointer(){}
    default boolean prepareExit(){return false;}
    default void stopSelf(){}
    default boolean dockAutoHide(){return true;}
    default void setDockAutoHide(boolean enabled){}


}
