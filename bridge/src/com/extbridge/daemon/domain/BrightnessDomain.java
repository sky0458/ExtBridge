package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.BrightnessRecord;
import com.extbridge.daemon.repo.BrightnessBackupRepository;

/** Policy operates on Settings values, not proof of physical panel brightness. */
public final class BrightnessDomain {
    private final BrightnessBackupRepository repo;
    public BrightnessDomain(BrightnessBackupRepository repo){this.repo=repo;}
    public boolean exists(){return repo.exists();}
    public boolean save(BrightnessRecord r){return repo.write(r.mode+"|"+r.level+"|"+r.fraction+(r.appliedLevel>=0?"|"+r.appliedLevel:"")+"\n");}
    public BrightnessRecord read(){return parse(repo.read());}
    public boolean clearAfterVisible(int observedLevel){return observedLevel>1&&repo.clear();}
    public static BrightnessRecord parse(String line){
        int mode=0,level=800,applied=-1;float fraction=.35f;
        try{
            if(line!=null&&!line.trim().isEmpty()){
                String[] p=line.trim().split("\\|");
                if(p.length>=1)mode=Integer.parseInt(p[0].trim());
                if(p.length>=2)level=Integer.parseInt(p[1].trim());
                if(p.length>=3){float f=Float.parseFloat(p[2].trim());if(Float.isFinite(f))fraction=f;}
                if(p.length>=4)applied=Integer.parseInt(p[3].trim());
            }
        }catch(RuntimeException bad){/* retain old safe/prefix fallback */}
        return new BrightnessRecord(mode,level,fraction,applied);
    }
    public static boolean externalVisibleChange(int observedLevel,int appliedLevel){return appliedLevel>=0&&observedLevel>1&&observedLevel!=appliedLevel;}
    public static int restoreLevel(BrightnessRecord r){return Math.max(20,r.level>1?r.level:800);}
    public static int restoreMode(BrightnessRecord r){return r.mode==1?1:0;}
}
