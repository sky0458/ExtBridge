package com.extbridge.helper.sky0458.controller;

import android.app.Activity;
import android.app.AlertDialog;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.widget.Toast;
import com.extbridge.helper.sky0458.R;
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
                    labels.add(activity.getString(R.string.presentation_close));commands.add(this::dismiss);
                }
                for(Choice choice:state.choices) {
                    String label=choice.local!=null
                            ? activity.getString(R.string.presentation_local_label,choice.local.id,choice.local.name,
                                    choice.local.width,choice.local.height,Math.round(choice.local.refreshHz))
                                + activity.getString(R.string.presentation_metrics_suffix,choice.local.densityDpi,choice.local.rotation*90,choice.local.state,choice.local.flags)
                            : activity.getString(R.string.presentation_remote_label,choice.remote.id);
                    if(choice.basicAllowed) {labels.add(label+activity.getString(R.string.presentation_basic_suffix));commands.add(()->select(choice,false));}
                    if(choice.legacyAllowed()) {labels.add(label+activity.getString(R.string.presentation_legacy_suffix));commands.add(()->select(choice,true));}
                    if(!choice.basicAllowed&&!choice.legacyAllowed()) {
                        labels.add(label+activity.getString(R.string.presentation_unavailable_suffix));commands.add(()->toast(R.string.presentation_unavailable));
                    }
                }
                if(chooser!=null) chooser.dismiss();
                AlertDialog.Builder builder=new AlertDialog.Builder(activity)
                    .setTitle(R.string.presentation_dialog).setNegativeButton(android.R.string.cancel,null);
                if(labels.isEmpty()) builder.setMessage(R.string.presentation_empty);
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
                if(!accepted){toast(R.string.presentation_stale);return;}
                if(legacy){toast(R.string.presentation_legacy_accepted);return;}
                if(!service.stillValid(choice.local,choice.epoch,now)){toast(R.string.presentation_changed);return;}
                show(choice.local,choice.epoch);
            });
        });
    }
    private void show(Screen screen,long epoch) {
        Display d=manager.getDisplay(screen.id);
        if(d==null||!d.isValid()){toast(R.string.presentation_disconnected);return;}
        ExternalPresentation next=new ExternalPresentation(activity,d);
        try {
            next.show();
            ExternalPresentation previous=window;
            window=next;output=screen;outputEpoch=epoch;
            next.setOnDismissListener(dialog->{if(window==next){window=null;output=null;}});
            if(previous!=null)previous.dismiss();
            toast(R.string.presentation_shown);
        } catch(RuntimeException failed) {next.dismiss();toast(R.string.presentation_failed);}
    }
    private void dismiss(){
        ExternalPresentation old=window;window=null;output=null;
        if(old!=null)old.dismiss();
    }
    private void toast(int text){Toast.makeText(activity,text,Toast.LENGTH_SHORT).show();}
}
