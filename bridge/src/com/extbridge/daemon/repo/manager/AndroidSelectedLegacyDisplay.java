package com.extbridge.daemon.repo.manager;
import android.hardware.display.DisplayManager;
import android.view.Display;
import java.util.function.*;
import com.extbridge.common.model.Screen;
import com.extbridge.common.repo.manager.AndroidScreenRepository;
/** Resolves only the selected matching current logical display; no fallback order scan. */
public final class AndroidSelectedLegacyDisplay{
    private final Supplier<DisplayManager> manager;private final BiPredicate<Integer,Long> matches;
    public AndroidSelectedLegacyDisplay(Supplier<DisplayManager> manager,BiPredicate<Integer,Long> matches){this.manager=manager;this.matches=matches;}
    public Display resolve(Screen target,boolean suspended){
        DisplayManager dm=manager.get();
        if(target==null||dm==null||suspended||!matches.test(target.id,target.generation))return null;
        Display d=dm.getDisplay(target.id);return AndroidScreenRepository.matchesLegacy(d,target)?d:null;
    }
    /** Name quarantine only, never an assertion about physical transport. */
    public boolean upstreamPresent(){
        DisplayManager dm=manager.get();if(dm==null)return false;
        try{for(Display d:dm.getDisplays())if("RedmiKPad-Extended".equals(d.getName())||"RedmiKPad-MirrorSide".equals(d.getName()))return true;}catch(RuntimeException ignored){}
        return false;
    }
    public boolean same(Screen target,int id){
        DisplayManager dm=manager.get();
        return target!=null&&target.id==id&&dm!=null&&matches.test(id,target.generation)&&AndroidScreenRepository.matchesLegacy(dm.getDisplay(id),target);
    }
}
