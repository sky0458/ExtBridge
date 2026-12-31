package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.TaskFacts;
import com.extbridge.daemon.repo.TaskListRepository;
import java.util.*;
import java.util.Map;

/** Exact v1 task aggregation: package collapse, ext first, first visible top, bound 10. */
public final class TaskListDomain {
    private final TaskListRepository repo;
    public TaskListDomain(TaskListRepository repo){this.repo=repo;}
    private static final class Item { int tid,flags; final String pkg; Item(int tid,String pkg,int flags){this.tid=tid;this.pkg=pkg;this.flags=flags;} }
    public static boolean skip(String pkg){
        return pkg==null||pkg.isEmpty()||"com.extbridge.helper.sky0458".equals(pkg)
                ||"com.miui.home".equals(pkg)||"com.android.systemui".equals(pkg)
                ||"com.miui.securitycenter".equals(pkg)||"com.android.launcher".equals(pkg)||"com.android.launcher3".equals(pkg);
    }
    public List<TaskFacts.Row> list(int vdId,boolean split,String slot0,String slot1,Map<String,Integer> appMode){
        LinkedHashMap<String,Item> map=new LinkedHashMap<>();
        boolean first=false;
        for(TaskFacts task:repo.running()){
            if(skip(task.pkg))continue;
            boolean ext=vdId>0&&task.displayId==vdId;
            int flags=2;
            if(ext){flags|=1;if(!first&&task.visible){flags|=4;first=true;}}
            Item item=map.get(task.pkg);
            if(item==null)map.put(task.pkg,new Item(task.taskId,task.pkg,flags));
            else {item.flags|=flags;if(ext&&item.tid<=0)item.tid=task.taskId;}
        }
        for(TaskFacts task:repo.recent()){
            if(skip(task.pkg))continue;
            int flags=(vdId>0&&task.displayId==vdId?1:0)|(task.running?2:0);
            Item item=map.get(task.pkg);
            if(item==null)map.put(task.pkg,new Item(task.taskId,task.pkg,flags));
            else{item.flags|=flags;if(item.tid<=0&&task.taskId>0)item.tid=task.taskId;}
        }
        Map<Integer,Integer> modes=repo.windowModes(vdId);
        List<TaskFacts.Row> ext=new ArrayList<>(), other=new ArrayList<>();
        for(Item item:map.values()){
            Integer wm=modes.get(item.tid);
            if(wm!=null?wm==5:appMode.getOrDefault(item.pkg,0)==3)item.flags|=8;
            if(split&&(item.pkg.equals(slot0)||item.pkg.equals(slot1)))item.flags|=16;
            ((item.flags&1)!=0?ext:other).add(new TaskFacts.Row(item.tid,item.pkg,item.flags));
        }
        List<TaskFacts.Row> out=new ArrayList<>(10);
        for(TaskFacts.Row row:ext){if(out.size()>=10)break;out.add(row);}
        for(TaskFacts.Row row:other){if(out.size()>=10)break;out.add(row);}
        return Collections.unmodifiableList(out);
    }
}
