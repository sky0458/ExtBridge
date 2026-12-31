package com.extbridge.daemon.repo;

/** Legacy input effects, still backed by the current daemon's generation-gated adapter. */
public interface LegacyInputCommands {
    int getMode();
    void setModeAndSync(int mode);
    void back();
    void home();
    void mouse(int action,float a1,float a2);
    void key(int keyCode,int metaState);
    void ascii(String text);
    void paste(boolean controlV);
    void sideTouch(int action,float x,float y);
    boolean capturedMouse(int action,float a1,float a2,float a3);
    boolean edgeHover(float px,float py);
    int cursorX();
    int cursorY();
    int lastInjectionStatus();
}
