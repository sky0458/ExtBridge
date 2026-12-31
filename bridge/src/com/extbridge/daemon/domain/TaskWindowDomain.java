package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.TaskRect;
import com.extbridge.daemon.repo.TaskWindowRepository;
/** Legacy task transition sequencing over neutral bounds and an Android-independent contract. */
public final class TaskWindowDomain {
    private final TaskWindowRepository repo;
    public TaskWindowDomain(TaskWindowRepository repo){this.repo=repo;}
    public int windowingMode(int id){return repo.windowingMode(id);}
    public TaskRect bounds(int id){return repo.bounds(id);}
    public boolean remove(int id){return repo.remove(id);}
    public boolean bringSplitFront(int id,TaskRect r){return repo.bringSplitFront(id,r);}
    private boolean usable(int id){return id>0&&repo.available();}
    public void forceWindowingMode(int id,int mode){
        if(!usable(id))return;
        if(!repo.applyTransaction(id,null,mode,null))repo.setWindowingModeFallback(id,mode);
    }
    private void clearAlwaysOnTop(int id){
        if(!usable(id))return;
        if(!repo.applyTransaction(id,false,-1,null))repo.clearAlwaysOnTopFallback(id);
    }
    private void transition(int id,int mode,TaskRect bounds){
        if(!repo.applyTransaction(id,false,mode,bounds)){clearAlwaysOnTop(id);forceWindowingMode(id,mode);}
    }
    public static TaskRect nudge(TaskRect r){
        int l=r.left,t=r.top,right=r.right,b=r.bottom;
        if(l>=2)l-=2;else if(right-l>64)right-=2;else b=Math.max(t+64,b-2);
        return new TaskRect(l,t,right,b);
    }
    /** WCT.setBounds alone can leave the task's old SurfaceFlinger transform. */
    public void resize(int id,TaskRect r,boolean forceEqual){
        if(!usable(id)||r==null)return;
        if(forceEqual&&r.same(repo.bounds(id)))repo.resize(id,nudge(r));
        repo.resize(id,r);
    }
    public void detachFullscreen(int id,boolean sync,int width,int height){
        if(!usable(id))return;
        if(sync){
            TaskRect full=new TaskRect(0,0,Math.max(600,width),Math.max(600,height));
            if(repo.windowingMode(id)!=6)transition(id,6,null);
            resize(id,full,true);
        }
        transition(id,1,new TaskRect(0,0,0,0));
    }
    public void multiWindow(int id,TaskRect bounds,boolean forceEqual){
        if(!usable(id))return;
        repo.moveToDisplay(id);
        repo.enableResizeable(id);
        if(repo.windowingMode(id)==5)transition(id,1,null);
        transition(id,6,null);
        resize(id,bounds,forceEqual);
    }
}
