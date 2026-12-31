package com.extbridge.daemon.domain;
import com.extbridge.common.domain.DisplaySettings;
import com.extbridge.daemon.model.*;
import com.extbridge.daemon.repo.ProjectionConfigRepository;
import com.extbridge.daemon.repo.ProjectionConfigRepository.ReportedMode;
import java.util.*;
/** Actual legacy virtual config and physical observation, without Android APIs or hidden-mode inference. */
public final class ProjectionConfigDomain {
    private final ProjectionConfigRepository repo;
    private volatile int physW=2560,physH=1440,virtW=2560,virtH=1440,dpi=240,rot,lastResult;
    private volatile float physFps=60f,virtFps=60f;
    private volatile boolean explicit;
    public ProjectionConfigDomain(ProjectionConfigRepository repo){this.repo=repo;}
    public int physicalWidth(){return physW;}public int physicalHeight(){return physH;}public float physicalFps(){return physFps;}
    public int virtualWidth(){return virtW;}public int virtualHeight(){return virtH;}public int dpi(){return dpi;}
    public float virtualFps(){return virtFps;}public int rotation(){return rot;}
    public boolean explicit(){return explicit;}public int lastPhysicalResult(){return lastResult;}
    private ProjectionConfigRecord record(){return new ProjectionConfigRecord(virtW,virtH,dpi,virtFps,repo.fullscreenPolicy(),rot,repo.sideMode(),explicit);}
    public String modesSummary(){
        try{StringBuilder b=new StringBuilder();
            for(ReportedMode m:repo.reportedModes()){
                if(b.length()>0)b.append(";");
                b.append(m.id()).append(":").append(m.width()).append("x").append(m.height()).append("@").append(String.format(java.util.Locale.US,"%.1f",m.fps()));
            }return b.toString();
        }catch(Throwable ignored){return "";}
    }
    public boolean load(){
        ProjectionConfigRecord c=repo.load(record());if(c==null)return false;
        virtW=c.width;virtH=c.height;dpi=c.dpi;virtFps=c.fps;rot=c.rotation;explicit=c.explicit;
        repo.loadPolicy(c.fullscreen,c.sideMode);return true;
    }
    public void save(){repo.save(record());}
    public PhysicalModeDelta observe(NativeModeFacts mode){
        if(mode==null)return new PhysicalModeDelta(false,false);
        boolean size=physW!=mode.width||physH!=mode.height,fps=Math.abs(physFps-mode.fps)>.2f;
        physW=mode.width;physH=mode.height;physFps=mode.fps;return new PhysicalModeDelta(size,fps);
    }
    public PhysicalModeDelta observeCurrent(){return observe(repo.currentMode());}
    public void prepareDesktop(){
        if(explicit)return;
        ReportedMode best=null;
        try{
            List<ReportedMode> modes=repo.reportedModes();List<NativeModeFacts> facts=new ArrayList<>();
            for(ReportedMode m:modes)facts.add(m==null?null:m.facts());
            int i=NativeModeDomain.chooseIndex(facts);best=i<0?null:modes.get(i);
        }catch(Throwable ignored){/* retain old failed best-mode query fallback */}
        if(best!=null){
            long curArea=(long)Math.max(0,physW)*Math.max(0,physH),bestArea=(long)best.width()*best.height();
            if(bestArea>curArea||(bestArea==curArea&&physFps<49.5f&&best.fps()>=49.5f)){
                if(best.request()){repo.sleep(120);observeCurrent();}
            }
        }
        if(DisplaySettings.validDims(physW,physH)){
            boolean swap=(DisplaySettings.normalizeRotation(rot)&1)==1;
            virtW=swap?physH:physW;virtH=swap?physW:physH;dpi=DisplaySettings.autoDpi(virtW,virtH);
            virtFps=physFps>=20f&&physFps<=240f?physFps:60f;
        }
    }
    public void syncPhysical(){
        int selected=repo.selectedId();if(selected<0||selected!=repo.activeId())return;
        NativeModeFacts cur=repo.currentMode();if(cur==null)return;
        boolean size=cur.width!=physW||cur.height!=physH, fps=Math.abs(cur.fps-physFps)>.2f;
        if(size||fps){
            observe(cur);
            if(repo.mirrorMode()==1&&size){repo.requestMirrorRebuild();return;}
            if(size)repo.transform();
            repo.reassert();repo.notifyHelper();
        }
    }
    private static ReportedMode choose(List<ReportedMode> modes,int physModeId,int fpsX100,int reqW,int reqH,float fps,int rotation){
        if(physModeId>0){
            for(ReportedMode m:modes)if(m.id()==physModeId)return m;
        }else if(fpsX100>0){
            int matchW=(rotation&1)==1?reqH:reqW,matchH=(rotation&1)==1?reqW:reqH;
            float bestScore=Float.MAX_VALUE;ReportedMode chosen=null;
            for(ReportedMode m:modes){
                float diff=Math.abs(m.fps()-fps);if(diff>2.5f)continue;
                int mw=m.width(),mh=m.height();boolean match=(mw==matchW&&mh==matchH)||(mw==matchH&&mh==matchW);
                long area=(long)mw*mh;float areaBias=Math.max(0f,4f-(area/2073600f));float score=diff+(match?0f:(5f+areaBias));
                if(score<bestScore){bestScore=score;chosen=m;}
            }
            return chosen;
        }
        return null;
    }
    public boolean apply(int reqW,int reqH,int reqDpi,int reqFpsX100,int physModeId,int reqRot){
        try{
            lastResult=0;
            if(!DisplaySettings.validDims(reqW,reqH)||reqDpi<80||reqDpi>640)return false;
            float fps=reqFpsX100>0?DisplaySettings.clampFps(reqFpsX100/100f,virtFps):virtFps;
            virtW=reqW;virtH=reqH;dpi=reqDpi;virtFps=fps;
            if(reqRot>=0)rot=DisplaySettings.normalizeRotation(reqRot);
            explicit=true;save();
            if(repo.selectedId()>=0){
                List<ReportedMode> modes=repo.reportedModes();
                if(!modes.isEmpty()){
                    ReportedMode chosen=choose(modes,physModeId,reqFpsX100,reqW,reqH,fps,rot);
                    if(chosen==null&&physModeId<=0&&reqFpsX100>0){lastResult=-1;int matchW=(rot&1)==1?reqH:reqW,matchH=(rot&1)==1?reqW:reqH;
                        System.out.println("EXTBRIDGE_PHYS_SKIP no EDID mode near "+fps+"Hz for "+matchW+"x"+matchH);}
                    if(chosen!=null){
                        if(chosen.request()){
                            repo.sleep(120);NativeModeFacts cur=repo.currentMode();
                            observe(cur);
                            boolean matched=cur==null||(((cur.width==chosen.width()&&cur.height==chosen.height())||(cur.width==chosen.height()&&cur.height==chosen.width()))&&Math.abs(cur.fps-chosen.fps())<=2.5f);
                            lastResult=matched?1:-3;
                            if(repo.schedulerAvailable()){repo.post(this::syncPhysical,250);repo.post(this::syncPhysical,700);}
                            System.out.println("EXTBRIDGE_PHYS_REQ mode="+chosen.id()+" target="+chosen.width()+"x"+chosen.height()+"@"+chosen.fps()+" actual="+physW+"x"+physH+"@"+physFps+" res="+lastResult);
                        }else lastResult=-2;
                    }
                }
            }
            repo.resizeOrRebuild();return true;
        }catch(Throwable t){t.printStackTrace();return false;}
    }
    public int rotate(int requested){
        int next=requested<0?(rot+1)%4:DisplaySettings.normalizeRotation(requested);
        boolean portrait=(next&1)==1;
        if((portrait&&virtW>virtH)||(!portrait&&virtH>virtW)){int t=virtW;virtW=virtH;virtH=t;}
        rot=next;explicit=true;save();repo.resizeOrRebuild();return rot;
    }
}
