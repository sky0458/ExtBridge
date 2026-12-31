package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.MirrorPollFacts;
public interface MirrorCursorPollCallbacks {
    boolean shuttingDown();
    boolean mirrorMode();
    boolean hasCursorSurface();
    boolean captured();
    boolean physicalCursorPresent();
    MirrorPollFacts geometry();
    void resetSample();
    boolean sample(float x,float y,long now,MirrorPollFacts g);
    void checkDisplay0Size();
}
