package com.extbridge.common.repo.manager;

import android.hardware.display.VirtualDisplay;
import android.view.Display;
import java.util.*;
import java.util.concurrent.Callable;

/** Create/release actual Android objects at the ownership boundary.
 * Invalid partially-created handles that cannot be released are retained for retry.
 */
public final class VirtualDisplayResources {
    private final OwnedDisplays owned;
    private final List<VirtualDisplay> failed = new ArrayList<>();
    public VirtualDisplayResources(OwnedDisplays owned){this.owned=owned;}
    public synchronized boolean retryFailed() {
        Iterator<VirtualDisplay> it=failed.iterator();
        while(it.hasNext()){
            VirtualDisplay value=it.next();
            try{release(value,-1);it.remove();}catch(RuntimeException denied){/* retain */}
        }
        return failed.isEmpty();
    }
    public synchronized VirtualDisplay create(Callable<VirtualDisplay> factory)throws Exception {
        if(!retryFailed())return null;
        owned.begin();
        int id=-1;
        VirtualDisplay value=null;
        try{
            value=factory.call();
            if(value==null)return null;
            Display d=value.getDisplay();
            if(d!=null)id=d.getDisplayId();
            if(d==null||id<=0){
                try{value.release();}catch(RuntimeException releaseFailure){failed.add(value);}
                return null;
            }
            return value;
        }finally{
            owned.finish(id);
        }
    }
    public synchronized void release(VirtualDisplay value,int knownId){
        if(value==null)return;
        int id=knownId;
        if(id<=0&&value.getDisplay()!=null)id=value.getDisplay().getDisplayId();
        owned.retiring(id);
        value.release();
        owned.released(id);
    }
}
