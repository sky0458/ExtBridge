package com.extbridge.helper.sky0458.model;
/** Running Android Service lifecycle effects. No Android dependency in the owner of publication state. */
public interface BridgeRuntimeHooks{
    boolean destroyed();
    void refresh();
    void edgeCapture(boolean enter);
}
