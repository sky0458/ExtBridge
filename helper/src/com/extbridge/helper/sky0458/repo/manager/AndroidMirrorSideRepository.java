package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import com.extbridge.helper.sky0458.repo.MirrorSideRepository;
import com.extbridge.helper.sky0458.model.MirrorSideTheme;
import java.util.function.*;
public final class AndroidMirrorSideRepository implements MirrorSideRepository<Context>{
    @FunctionalInterface public interface Touch{void send(int action,float x,float y);}
    private final Function<Context,MirrorSideTheme> theme;
    private final IntSupplier mode;
    private final IntConsumer side,mirror;
    private final Consumer<Context> refresh;
    private final Touch touch;
    public AndroidMirrorSideRepository(Function<Context,MirrorSideTheme> theme,IntSupplier mode,IntConsumer side,IntConsumer mirror,Consumer<Context> refresh,Touch touch){
        this.theme=theme;this.mode=mode;this.side=side;this.mirror=mirror;this.refresh=refresh;this.touch=touch;
    }
    public MirrorSideTheme theme(Context ctx){return theme.apply(ctx);}
    public int sideMode(){return mode.getAsInt();}
    public void setSideMode(int m){side.accept(m);}
    public void setMirrorMode(int m){mirror.accept(m);}
    public void refresh(Context c){refresh.accept(c);}
    public void touch(int action,float x,float y){touch.send(action,x,y);}
}
