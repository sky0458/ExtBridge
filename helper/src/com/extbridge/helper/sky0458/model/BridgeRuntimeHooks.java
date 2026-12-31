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
    default void moveCursor(float x,float y,boolean pressing){}
    default int rightClickTarget(int x,int y){return 0;}
    default boolean blackoutActive(){return false;}
    default boolean toggleBlackout(){return false;}
    default void dockHidden(boolean hidden){}
    default void overlayHostChanged(){}
    default void hostTouch(float x,float y){}
    default boolean deleteHostedWidget(int widgetId){return false;}
    default boolean assignSplit(int slot,int taskId,String pkg,String cls){return false;}




}
