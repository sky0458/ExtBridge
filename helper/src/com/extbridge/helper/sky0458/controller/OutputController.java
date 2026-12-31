package com.extbridge.helper.sky0458.controller;

import android.app.Activity;
import android.app.AlertDialog;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.widget.Toast;
import com.extbridge.common.model.Screen;
import com.extbridge.helper.sky0458.service.OutputService;
import com.extbridge.helper.sky0458.model.DisplayChoices.*;
import java.util.*;
import java.util.concurrent.*;

/** UI owns Presentation and generations; background worker owns catalog/Binder calls. */
public final class OutputController implements DisplayManager.DisplayListener, AutoCloseable {
    private final Activity activity;
    private final DisplayManager manager;
    private final OutputService service;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private ExternalPresentation window;
    private Screen output;
    private long outputEpoch;
    private boolean running,closed,refreshing;
    private long revision;
    private AlertDialog chooser;

    public OutputController(Activity activity,DisplayManager manager,OutputService service) {
        this.activity=activity;this.manager=manager;this.service=service;
    }
    private final Runnable poll=new Runnable() {
        @Override public void run() {
            if(!running) return;
            refresh();
            ui.postDelayed(this,1000);
        }
    };
    public void start() {
        if(running||closed) return;
        running=true;
        try {manager.registerDisplayListener(this,ui);} catch(RuntimeException ignored) {}
        ui.post(poll);
    }
    public void stop() {
        if(!running) return;
        running=false;revision++;
        ui.removeCallbacks(poll);
        try {manager.unregisterDisplayListener(this);} catch(RuntimeException ignored){}
        if(chooser!=null) {chooser.dismiss();chooser=null;}
        dismiss();
    }
    @Override public void close() {stop();closed=true;worker.shutdownNow();}
    @Override public void onDisplayAdded(int id) {refresh();}
    @Override public void onDisplayChanged(int id) {refresh();}
    @Override public void onDisplayRemoved(int id) {
        revision++;
        service.removed(id);
        if(output!=null&&output.id==id)dismiss();
        if(chooser!=null){chooser.dismiss(); chooser=null;}
        refresh();
    }
    private void refresh() {
        if(!running||refreshing) return;
        refreshing=true;
        long token=revision;
        worker.execute(()->{
            OutputService.State state;
            try { state=service.refresh(); }
            catch(RuntimeException failure) {
                ui.post(()->{refreshing=false;if(running&&token==revision)dismiss();});
                return;
            }
            ui.post(()->{
                refreshing=false;
                if(!running||token!=revision)return;
                if(output!=null&&!service.stillValid(output,outputEpoch,state))dismiss();
            });
        });
    }
    public void openChooser() {
        if(!running||closed)return;
        final long token=++revision;
        worker.execute(()->{
            OutputService.State state=service.refresh();
            ui.post(()->{
                if(!running||token!=revision)return;
                List<String> labels=new ArrayList<>();
                List<Runnable> commands=new ArrayList<>();
                if(window!=null) {
                    labels.add("关闭基础外屏输出");commands.add(this::dismiss);
                }
                for(Choice choice:state.choices) {
                    String label=choice.local!=null ? "Display #"+choice.local.id+" · "+choice.local.name
                            +" · "+choice.local.width+"×"+choice.local.height+" · "+Math.round(choice.local.refreshHz)+"Hz（逻辑）"
                            :"守护进程可见 Display #"+choice.remote.id;
                    if(choice.basicAllowed) {labels.add(label+" / Presentation 基础输出");commands.add(()->select(choice,false));}
                    if(choice.legacyAllowed()) {labels.add(label+" / 旧桌面或镜像接管");commands.add(()->select(choice,true));}
                    if(!choice.basicAllowed&&!choice.legacyAllowed()) {
                        labels.add(label+" / 暂不可用");commands.add(()->toast("未确认输出能力，不能接管"));
                    }
                }
                if(chooser!=null) chooser.dismiss();
                AlertDialog.Builder builder=new AlertDialog.Builder(activity)
                    .setTitle("独立外屏（仅显示可见候选）").setNegativeButton("取消",null);
                if(labels.isEmpty()) builder.setMessage("没有可用外屏；请连接支持 Presentation 的屏幕。");
                else builder.setItems(labels.toArray(new String[0]),(dialog,index)->commands.get(index).run());
                chooser=builder.show();
            });
        });
    }
    private void select(Choice choice,boolean legacy) {
        if(!running)return;
        long token=++revision;
        if(legacy)dismiss();
        worker.execute(()->{
            boolean accepted=legacy?service.selectLegacy(choice):service.prepareBasic(choice);
            OutputService.State now=service.refresh();
            ui.post(()->{
                if(!running||token!=revision)return;
                if(!accepted){toast("外屏连接已变化或能力不可用，请重新选择");return;}
                if(legacy){toast("旧接管请求已接受，实际状态请查看控制台");return;}
                if(!service.stillValid(choice.local,choice.epoch,now)){toast("外屏已变化，未开启");return;}
                show(choice.local,choice.epoch);
            });
        });
    }
    private void show(Screen screen,long epoch) {
        Display d=manager.getDisplay(screen.id);
        if(d==null||!d.isValid()){toast("外屏已断开");return;}
        ExternalPresentation next=new ExternalPresentation(activity,d);
        try {
            next.show();
            ExternalPresentation previous=window;
            window=next;output=screen;outputEpoch=epoch;
            next.setOnDismissListener(dialog->{if(window==next){window=null;output=null;}});
            if(previous!=null)previous.dismiss();
            toast("基础外屏窗口已创建，请在外屏确认画面");
        } catch(RuntimeException failed) {next.dismiss();toast("系统拒绝基础外屏窗口");}
    }
    private void dismiss(){
        ExternalPresentation old=window;window=null;output=null;
        if(old!=null)old.dismiss();
    }
    private void toast(String text){Toast.makeText(activity,text,Toast.LENGTH_SHORT).show();}
}
