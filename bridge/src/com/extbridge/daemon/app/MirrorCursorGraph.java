package com.extbridge.daemon.app;
import android.os.Handler;
import java.lang.reflect.Method;
import java.util.function.*;
import com.extbridge.daemon.repo.MirrorCursorPollCallbacks;
import com.extbridge.daemon.repo.manager.*;
import com.extbridge.daemon.domain.MirrorCursorTimingDomain;
public final class MirrorCursorGraph{
    private MirrorCursorGraph(){}
    public static AndroidMirrorCursorRenderer renderer(AndroidProjectionResources resources,Supplier<Handler> h,BooleanSupplier shutdown,BooleanSupplier gestureActive,
            IntSupplier mode,IntSupplier width,IntSupplier height,Supplier<float[]> position){
        return new AndroidMirrorCursorRenderer(resources,h,shutdown,gestureActive,mode,width,height,position,MirrorCursorTimingDomain::hideDelay);
    }
    public static AndroidMirrorCursorPoller poller(Supplier<Handler> h,Supplier<Method> method,Supplier<Object> im,MirrorCursorPollCallbacks callbacks){
        return new AndroidMirrorCursorPoller(h,method,im,callbacks,MirrorCursorTimingDomain::pollDelay);
    }
}
