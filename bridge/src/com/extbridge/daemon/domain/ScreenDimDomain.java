package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.ScreenBrightnessRepository;
/** Single owner of dim/restore state and lock. A durable backup must exist before changing Settings. */
public final class ScreenDimDomain {
    private final BrightnessDomain journal;
    private final ScreenBrightnessRepository platform;
    private volatile boolean dimmed;
    private BrightnessRecord saved=new BrightnessRecord(0,100,-1f);
    private int appliedLevel=-1;
    public ScreenDimDomain(BrightnessDomain journal,ScreenBrightnessRepository platform){this.journal=journal;this.platform=platform;}
    public boolean dimmed(){return dimmed;}
    public boolean restorePending(){return dimmed||journal.exists();}
    public synchronized void restoreOrphan(){
        if(!journal.exists())return;
        saved=journal.read();appliedLevel=saved.appliedLevel;
        dimmed=true;
        set(0);
    }
    public synchronized boolean set(int arg){
        try{
            boolean wantDim=arg<0?!dimmed:arg==1;
            if(!wantDim&&!dimmed&&!journal.exists())return true;
            if(wantDim){
                if(!platform.selectedExternalAccepted())return false;
                BrightnessMeasurement m=platform.measurement();
                if(!dimmed){
                    saved=platform.recordBeforeDim(m.current);
                    if(!journal.save(saved)){
                        System.err.println("EXTBRIDGE_SCREEN_DIM_ABORT backup write failed");
                        return false;
                    }
                }
                platform.applyDim(m.minimum);
                dimmed=true;
                appliedLevel=platform.readCurrentSetting();
                journal.save(new BrightnessRecord(saved.mode,saved.level,saved.fraction,appliedLevel));
                platform.restoreFocusIfNeeded();
                System.out.println("EXTBRIDGE_SCREEN_DIM=1 min="+m.minimum+" savedMode="+saved.mode+" savedInt="+saved.level+" savedFloat="+saved.fraction);
                return true;
            }
            int current=platform.readCurrentSetting();
            if(BrightnessDomain.externalVisibleChange(current,appliedLevel)){
                dimmed=false;journal.clearAfterVisible(current);return true;
            }
            int restoreInt=BrightnessDomain.restoreLevel(saved),restoreMode=BrightnessDomain.restoreMode(saved);
            platform.restore(restoreInt,restoreMode,saved.fraction);
            int verifyInt=platform.readCurrentSetting();
            dimmed=false;
            if(verifyInt>1)journal.clearAfterVisible(verifyInt);
            else System.err.println("EXTBRIDGE_SCREEN_DIM_RESTORE_UNVERIFIED keeping backup verifyInt="+verifyInt);
            System.out.println("EXTBRIDGE_SCREEN_DIM=0 restoreInt="+restoreInt+" verifyInt="+verifyInt+" restoreFloat="+saved.fraction+" mode="+restoreMode);
            return verifyInt>1;
        }catch(Throwable t){System.out.println("EXTBRIDGE_SCREEN_DIM_ERR="+t);return false;}
    }
}
