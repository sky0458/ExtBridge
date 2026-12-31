package com.extbridge.daemon.domain;
import com.extbridge.common.model.Screen;
import com.extbridge.common.domain.*;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.ProjectionRuntimeRepository;
import java.util.List;
/** Actual lifecycle of the one selected legacy output, attach resources, evidence/lease gates and modes. */
public final class ProjectionRuntimeDomain{
    private final ProjectionRuntimeRepository repo;
    private volatile Screen target;private Screen lastGeometry;
    private volatile boolean suspended,accepted,forceRebuild,sideAttempted;
    private volatile long generation,lastHomeCheck;
    private volatile int extId=-1,desktopId=-1,sideId=-1,lastPushedId=-1,createdW,createdH,lastSideAttempt=-1;
    private volatile String unique,render="NONE";
    private volatile int mirrorMode,sideMode=1,fullscreenPolicy=1,lastAppliedSide=-1;
    private volatile MirrorGeometry geometry=new MirrorGeometry(0,0,0,0,0,0);
    private int lastD0W,lastD0H,mirX,mirY,mirW,mirH;
    private static final int EDGE_MARGIN=48;
    public ProjectionRuntimeDomain(ProjectionRuntimeRepository repo){this.repo=repo;}
    public Screen target(){return target;}public boolean suspended(){return suspended;}public boolean accepted(){return accepted;}public long generation(){return generation;}
    public int extId(){return extId;}public int desktopId(){return desktopId;}public int sideId(){return sideId;}public int lastPushedId(){return lastPushedId;}
    public void markPushed(int id){lastPushedId=id;}
    public String unique(){return unique;}public String render(){return render;}
    public int mirrorMode(){return mirrorMode;}public int sideMode(){return sideMode;}public int fullscreenPolicy(){return fullscreenPolicy;}
    public boolean forceRebuild(){return forceRebuild;}public boolean sideAttempted(){return sideAttempted;}public int lastSideAttempt(){return lastSideAttempt;}
    public MirrorGeometry geometry(){return geometry;}public int d0W(){return lastD0W;}public int d0H(){return lastD0H;}
    public void clearForce(){forceRebuild=false;}public void clearSideAttempt(){sideAttempted=false;}
    public void loadPolicy(int full,int side){fullscreenPolicy=full;sideMode=side;}
    public void resetMirror(){mirrorMode=0;}
    public void requestLegacy(){suspended=false;}
    public void suspendLegacy(){
        suspended=true;
        if(extId>0||repo.desktopPresent()||repo.sidePresent())repo.cleanup(true);
        target=null;repo.notifyHelper();
    }
    public void removed(int id){
        if(target!=null&&target.id==id){target=null;repo.cleanup(false);repo.notifyHelper();}
    }
    public boolean inputAuthorized(long expected){return expected==generation&&accepted&&!suspended&&extId>0&&repo.resolvedExternalId()==extId;}
    public boolean canRunLease(long expected){return expected==generation&&!repo.shuttingDown()&&!suspended&&extId>0;}
    public void invalidate(){++generation;accepted=false;}
    public void clearCreated(){createdW=createdH=0;}
    public void clearProjectionState(){
        extId=desktopId=sideId=-1;mirW=mirH=0;geometry=new MirrorGeometry(0,0,0,0,0,0);lastAppliedSide=-1;unique=null;render="NONE";
    }
    public void failAttach(String code){
        System.err.println("EXTBRIDGE_LEGACY_ATTACH_FAILED "+code);suspended=true;repo.suspendCatalog();repo.cleanup(true);target=null;repo.notifyHelper();
    }
    private void reconcile(){
        repo.refreshCatalog();if(suspended)return;
        Screen next=repo.selected(),previous=target;
        if(previous!=null&&(next==null||previous.id!=next.id||previous.generation!=next.generation)){
            boolean switching=next!=null&&repo.matches(previous.id,previous.generation);
            if(!switching)target=null;
            repo.cleanup(switching);target=null;
        }
        target=next;
    }
    public void beforeTick(){
        long now=repo.uptime();
        if(!repo.helperAlive()&&now-repo.lastPushAttempt()>=2500L&&repo.helperRunning())repo.push(false);
        if(extId>0&&!suspended&&now-lastHomeCheck>=3000L){lastHomeCheck=now;repo.scheduleHomeSanitize();}
    }
    public void tickLocked(){
        if(repo.shuttingDown())return;
        if(!repo.retryFailedRelease()){System.err.println("EXTBRIDGE_RELEASE_PENDING");return;}
        if(!suspended&&repo.upstreamPresent()){
            suspended=true;repo.suspendCatalog();
            if(extId>0||repo.desktopPresent()||repo.sidePresent())repo.cleanup(true);
            target=null;repo.notifyHelper();return;
        }
        reconcile();
        int id=repo.resolvedExternalId();
        if(id<0){
            lastPushedId=-1;
            if(extId>=0||repo.desktopPresent()||repo.mirrorPresent()||repo.sidePresent()){System.out.println("EXTBRIDGE_DETACHED");repo.cleanup(false);}
            return;
        }
        Screen prior=lastGeometry,current=target;lastGeometry=current;
        PhysicalModeDelta delta=repo.observeCurrent();
        boolean size=delta.size||(prior!=null&&current!=null&&!current.sameGeometry(prior));
        repo.updateLegacy(id,size,delta.fps);
    }
    public void attachDesktop(int id){
        if(id<=0||repo.resolvedExternalId()!=id)return;
        if(repo.desktopPresent()||repo.sidePresent()){System.err.println("EXTBRIDGE_RELEASE_PENDING");return;}
        forceRebuild=false;
        try{
            repo.prepareDesktopConfig();
            System.out.println("EXTBRIDGE_ATTACHING extId="+id+" phys="+repo.physicalW()+"x"+repo.physicalH()+"@"+repo.physicalFps()+" virt="+repo.width()+"x"+repo.height()+"@"+repo.dpi()+" rot="+(repo.rotation()*90));
            boolean bbq=repo.prepareDesktopSurface(repo.width(),repo.height(),repo.fps(),mode->render=mode);
            int flags=fullscreenPolicy==1?0x444B:0x44CB;
            DesktopAttachment d=repo.createDesktop(repo.width(),repo.height(),repo.dpi(),repo.fps(),flags);
            if(d==null){System.out.println("EXTBRIDGE_CREATE_VD_FAILED");failAttach("CREATE_VD_FAILED");return;}
            desktopId=d.id;createdW=repo.width();createdH=repo.height();unique=d.unique;
            repo.windowPolicy(desktopId,fullscreenPolicy==1);
            if(!bbq)repo.desktopMirrorFallback(desktopId);
            extId=id;
            if(!applyTransform()||!reassert()){failAttach("DESKTOP_REQUEST_REJECTED");return;}
            repo.pointerCenter(repo.width()*.5f,repo.height()*.5f,false);
            repo.syncInput();repo.launchLauncher();repo.scheduleHomeSanitize();repo.push(true);
            if(repo.schedulerAvailable()){
                if(repo.splitActive())repo.post(repo::relayoutSplit,220L);
                else repo.post(repo::fullscreenLauncher,220L);
            }
            repo.notifyHelper();System.out.println("EXTBRIDGE_ATTACHED_OK vdId="+desktopId+" render="+render);System.out.flush();
        }catch(Throwable t){failAttach("DESKTOP_EXCEPTION_"+t.getClass().getSimpleName());}
    }
    public void attachMirror(int id){
        if(id<=0||repo.resolvedExternalId()!=id)return;
        if(repo.desktopPresent()||repo.sidePresent()){System.err.println("EXTBRIDGE_RELEASE_PENDING");return;}
        forceRebuild=false;
        try{
            if(!repo.prepareMirrorMain()){
                extId=id;desktopId=sideId=-1;render="NATIVE_MIRROR_STOCK";accepted=false;
                repo.stockMirror(id);repo.push(true);repo.notifyHelper();System.out.println("EXTBRIDGE_MIRROR_FALLBACK_STOCK extId="+id);return;
            }
            boolean sideReady=false;
            if(sideMode>0){
                sideAttempted=true;lastSideAttempt=sideMode;
                try{
                    repo.prepareSideSurface(repo.physicalW(),repo.physicalH());
                    if(repo.sideSurfacePresent()){
                        int sideDpi=Math.max(120,Math.min(360,Math.round(Math.min(repo.physicalW(),repo.physicalH())*200f/1440f)));
                        SideAttachment side=repo.createSide(repo.physicalW(),repo.physicalH(),sideDpi,DisplaySettings.clampFps(repo.physicalFps(),60f));
                        if(side!=null){sideId=side.id;repo.windowPolicy(sideId,false);sideReady=true;System.out.println("EXTBRIDGE_SIDE_VD_OK id="+sideId+" flags=0x"+Integer.toHexString(side.flags));}
                    }
                }catch(Throwable t){t.printStackTrace();}
                if(!sideReady){repo.releaseFailedSide(sideId);sideId=-1;}
            }
            extId=id;desktopId=-1;repo.pointerCenter(repo.physicalW()*.5f,repo.physicalH()*.5f,true);
            render=sideReady?"MIRROR_SIDEBAR":"MIRROR_COMP";lastAppliedSide=-1;
            repo.initializeCursor();repo.registerMirrorListener();updateMirrorGeometry(false);
            if(mirW<=0||mirH<=0||!reassert()){failAttach("MIRROR_REQUEST_REJECTED");return;}
            repo.grantWidget();repo.startCursor();repo.push(true);repo.notifyHelper();
            System.out.println("EXTBRIDGE_MIRROR_ATTACHED extId="+id+" sideVdId="+sideId+" d0="+lastD0W+"x"+lastD0H+" mir="+mirW+"x"+mirH+"@"+mirX+","+mirY);System.out.flush();
        }catch(Throwable t){failAttach("MIRROR_EXCEPTION_"+t.getClass().getSimpleName());}
    }
    public boolean updateMirrorGeometry(boolean notify){
        try{
            if(!repo.mirrorLayoutReady())return false;
            int[] d0=repo.display0Size();int w=d0[0]>0&&d0[1]>0?d0[0]:1920,h=d0[0]>0&&d0[1]>0?d0[1]:1200;
            int pw=repo.physicalW(),ph=repo.physicalH();
            MirrorGeometry next=MirrorGeometry.fit(pw,ph,w,h,sideMode,EDGE_MARGIN);
            float fit=Math.min(pw/(float)w,ph/(float)h);
            boolean changed=w!=lastD0W||h!=lastD0H||next.mirW!=mirW||next.mirH!=mirH||next.mirX!=mirX||next.mirY!=mirY||sideMode!=lastAppliedSide;
            if(!changed&&notify)return false;
            lastD0W=w;lastD0H=h;mirW=next.mirW;mirH=next.mirH;mirX=next.mirX;mirY=next.mirY;geometry=next;lastAppliedSide=sideMode;
            int left=Math.max(0,mirX),right=Math.max(0,pw-(mirX+mirW)),top=Math.max(0,mirY),bottom=Math.max(0,ph-(mirY+mirH));
            boolean horiz=left>=EDGE_MARGIN||right>=EDGE_MARGIN,vert=!horiz&&(top>=EDGE_MARGIN||bottom>=EDGE_MARGIN);
            boolean single=horiz?((left<EDGE_MARGIN&&right>=EDGE_MARGIN)||(right<EDGE_MARGIN&&left>=EDGE_MARGIN)):((top<EDGE_MARGIN&&bottom>=EDGE_MARGIN)||(bottom<EDGE_MARGIN&&top>=EDGE_MARGIN));
            repo.mirrorLayout(pw,ph,w,h,mirX,mirY,mirW,mirH,fit,sideMode,EDGE_MARGIN,left,top,horiz,vert,single);
            if(notify&&changed)repo.notifyHelper();return changed;
        }catch(Throwable t){t.printStackTrace();return false;}
    }
    public boolean applyTransform(){return repo.desktopTransform(repo.physicalW(),repo.physicalH(),repo.width(),repo.height(),DisplaySettings.normalizeRotation(repo.rotation()));}
    public boolean reassert(){
        try{
            if(extId<=0||!repo.rootPresent()||!repo.canReplace()||repo.resolvedExternalId()!=extId)return accepted=false;
            return accepted=repo.reassert(extId);
        }catch(Throwable failure){return accepted=false;}
    }
    public void unbind(boolean requested,int previous){
        try{if(requested&&previous>0&&target!=null&&target.id==previous&&repo.matches(previous,target.generation))repo.unbind(previous);}catch(Throwable ignored){}
    }
    public boolean oldGestureValid(int drag){return repo.oldGestureValid(mirrorMode==1,drag);}
    public void liveResize(){
        boolean flipped=repo.desktopPresent()&&createdW>0&&createdH>0&&((createdW>createdH)!=(repo.width()>repo.height()));
        if(flipped){
            List<Integer> prior=repo.collectTasks(desktopId);
            forceRebuild=true;repo.tick();
            if(desktopId>0&&!prior.isEmpty()&&repo.taskPlatformAvailable())for(int tid:prior)repo.moveTask(tid,desktopId);
            repo.notifyHelper();return;
        }
        if(repo.desktopPresent()&&"BBQ".equals(render)&&repo.resizeReady()){
            try{
                if(repo.resizeDesktop(desktopId,repo.width(),repo.height(),repo.dpi(),repo.fps())){
                    applyTransform();
                    if(repo.schedulerAvailable())repo.post(this::applyTransform,150L);
                    repo.pointerLimit(repo.width()-1f,repo.height()-1f);reassert();
                    if(repo.splitActive()){
                        if(repo.schedulerAvailable()){repo.post(repo::relayoutSplit,300L);repo.post(repo::relayoutSplit,900L);repo.post(repo::relayoutSplit,1850L);}
                        else repo.relayoutSplit();
                    }
                    repo.notifyHelper();System.out.println("EXTBRIDGE_RESIZED "+repo.width()+"x"+repo.height()+"@"+repo.dpi()+"fps="+repo.fps()+" rot="+(repo.rotation()*90));return;
                }
            }catch(Throwable t){t.printStackTrace();}
        }
        forceRebuild=true;repo.notifyHelper();
    }
    public void rebuild(){forceRebuild=true;sideAttempted=false;repo.tick();}
    public void setMirror(int req){
        int prev=mirrorMode;mirrorMode=req<0?(prev==0?1:0):(req==1?1:0);
        if(prev!=mirrorMode){sideAttempted=false;repo.splitExitIfActive();}
        if(mirrorMode!=1)repo.saveConfig();
        repo.tick();repo.notifyHelper();
    }
    public void setFullscreen(int req){
        int next=req<0?(fullscreenPolicy==0?1:0):(req!=0?1:0);
        if(next!=fullscreenPolicy){
            fullscreenPolicy=next;repo.saveConfig();
            if(fullscreenPolicy==0)repo.resetOwnedCompat();
            if(desktopId>0)repo.windowPolicy(desktopId,fullscreenPolicy==1);
            if(mirrorMode!=1&&repo.desktopPresent()){forceRebuild=true;repo.tick();}
            repo.notifyHelper();
        }
    }
    public void setSide(int req){
        int prev=sideMode,next=req<0?(prev+1)%4:Math.max(0,Math.min(3,req));
        if(next!=prev){
            sideMode=next;sideAttempted=false;repo.saveConfig();
            if(mirrorMode==1){if((prev==0)!=(next==0))forceRebuild=true;repo.tick();}
            repo.notifyHelper();
        }
    }
    public void requestMirrorRebuild(){forceRebuild=true;sideAttempted=false;repo.tick();}
}
