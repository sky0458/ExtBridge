package com.extbridge.daemon.domain;

import com.extbridge.daemon.repo.LegacyProjectionRepository;

/** Mode-specific lifecycle orchestration. Executed under the caller's display lease lock.
 * The repository is queried after each cleanup, because cleanup mutates live resources.
 * FPS-only updates notify the helper without forcing a geometry rebuild.
 */
public final class LegacyProjectionDomain {
    private final LegacyProjectionRepository repo;
    public LegacyProjectionDomain(LegacyProjectionRepository repo){this.repo=repo;}
    public void update(int extId,boolean physSizeChanged,boolean physFpsChanged){
        if(repo.mirrorMode()){
            if(repo.desktopPresent())repo.cleanup();
            if(repo.forceRebuild()){
                repo.clearForceRebuild();
                repo.clearSideAttempt();
                repo.cleanup();
            }
            if(physSizeChanged&&(repo.mirrorPresent()||repo.sidePresent())){
                repo.clearSideAttempt();
                repo.cleanup();
            }
            boolean needSide=repo.sideMode()>0;
            boolean stockFallback=repo.stockFallback();
            boolean sideRetryNeeded=needSide&&!repo.sidePresent()&&(!repo.sideAttempted()||repo.lastSideAttemptMode()!=repo.sideMode());
            boolean needAttachMirror=extId!=repo.externalId()
                    ||(!stockFallback&&(!repo.rootPresent()||!repo.mirrorPresent()||sideRetryNeeded||(!needSide&&repo.sidePresent())));
            if(needAttachMirror){
                repo.cleanup();
                repo.attachMirror(extId);
                repo.markPushedId(extId);
            }else{
                boolean geomUpdated=false;
                if(!stockFallback){
                    geomUpdated=repo.updateMirrorGeometry();
                    if(!repo.reassert()){repo.failAttach("MIRROR_REASSERT_REJECTED");return;}
                    if(repo.sideId()>0)repo.rescueSideTasks(repo.sideId());
                }
                if((physSizeChanged||physFpsChanged)&&!geomUpdated)repo.notifyHelper();
                pushOnIdChange(extId);
            }
            return;
        }
        if(repo.mirrorPresent()||repo.sidePresent()||repo.stockFallback()){
            repo.clearSideAttempt();
            repo.cleanup();
        }
        if(repo.forceRebuild()&&repo.desktopPresent()){
            repo.clearForceRebuild();
            repo.cleanup();
        }
        if(extId!=repo.externalId()||!repo.desktopPresent()){
            repo.cleanup();
            repo.attachDesktop(extId);
            repo.markPushedId(extId);
        }else{
            if(physSizeChanged)repo.applySurfaceTransform();
            if(physSizeChanged||physFpsChanged)repo.notifyHelper();
            if(!repo.reassert()){repo.failAttach("DESKTOP_REASSERT_REJECTED");return;}
            repo.checkInput();
            repo.enforceRunningTasks();
            pushOnIdChange(extId);
        }
    }
    private void pushOnIdChange(int extId){
        if(extId!=repo.lastPushedId()){
            repo.markPushedId(extId);
            if(!repo.helperBinderAlive())repo.pushBinder();
        }
    }
}
