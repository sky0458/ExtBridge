package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.InjectionOutcome;
public interface KeyboardRuntimeRepository {
    boolean validExternal();boolean injectionAvailable();int mirrorMode();int desktopId();boolean helperTopDefault();
    void focus(int displayId);
    InjectionOutcome keyPair(int displayId,int keyCode,int metaState);
    void ascii(int displayId,String text);
    void backFallback(int displayId);
}
