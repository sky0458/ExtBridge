package com.extbridge.daemon.domain;

import com.extbridge.daemon.repo.LegacyRestoreRepository;

/** Order matters: invalidate lease, restore brightness, release old gesture,
 * then input association, owned resources, and finally split/global settings.
 * No later target is ever supplied for an old gesture release.
 */
public final class LegacyRestoreDomain {
    private final LegacyRestoreRepository repo;
    public LegacyRestoreDomain(LegacyRestoreRepository repo){this.repo=repo;}
    public void cleanup(boolean unbindWm){
        if(unbindWm&&repo.shuttingDown()&&repo.cleanupDoneOnShutdown())return;
        if(unbindWm&&repo.shuttingDown())repo.markCleanupDoneOnShutdown();
        repo.invalidateProjection();
        repo.unregisterMirrorListener();
        boolean extUnplugged=repo.externalUnplugged();
        if(extUnplugged)repo.clearSideAttempt();
        if(unbindWm||repo.shuttingDown()||extUnplugged){
            if(repo.brightnessRestorePending())repo.restoreBrightness();
        }
        if(repo.oldGestureTargetValid())repo.releaseOldGesture();
        else repo.clearGestureLocally();
        repo.stopMirrorCursor();
        repo.unbindInput();
        int prevExtId=repo.externalId(),prevVdId=repo.desktopId();
        repo.unbindWindowManager(unbindWm,prevExtId);
        repo.releaseVirtuals();
        repo.releaseQueues();
        repo.releaseSurfaces();
        repo.releaseLayers();
        repo.clearProjectionState();
        if(unbindWm||repo.shuttingDown()||repo.mirrorMode()||extUnplugged){
            if(repo.splitActive()&&prevVdId>0)repo.exitSplitAndRestore();
            else repo.clearSplitState();
        }
        if(unbindWm||repo.shuttingDown()||extUnplugged){
            repo.restoreGlobalFullscreen();
            repo.resetAppCompat();
        }
    }
}
