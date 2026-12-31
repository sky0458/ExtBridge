package com.extbridge.helper.sky0458.repo.manager;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.extbridge.helper.sky0458.repo.SideCaptureRepository;
import com.extbridge.helper.sky0458.protocol.ManifestComponents;
public final class AndroidSideCaptureRepository implements SideCaptureRepository<Context>{
    private final Runnable release;
    public AndroidSideCaptureRepository(Runnable release){this.release=release;}
    public void launch(Context ctx){
        try {
            Intent i = new Intent().setClassName(ctx,ManifestComponents.SIDE_CAPTURE);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            if (Build.VERSION.SDK_INT >= 26) {
                ActivityOptions ao = ActivityOptions.makeBasic();
                ao.setLaunchDisplayId(0);
                try {
                    ActivityOptions.class.getMethod("setLaunchWindowingMode", int.class).invoke(ao, 1);
                } catch (Throwable ignored) {}
                ctx.startActivity(i, ao.toBundle());
            } else {
                ctx.startActivity(i);
            }
        } catch (Throwable ignored) {}
    }
    public void releaseDaemonCapture(){release.run();}
}
