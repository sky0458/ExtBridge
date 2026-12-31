package com.extbridge.daemon.app;
import android.content.Context;
import android.hardware.display.DisplayManager;
import java.nio.file.Paths;
import java.util.function.*;
import com.extbridge.daemon.domain.*;
import com.extbridge.daemon.repo.database.BrightnessBackupFile;
import com.extbridge.daemon.repo.manager.AndroidScreenBrightnessRepository;
import com.extbridge.daemon.service.ScreenDimService;
public final class ScreenDimGraph {
    private ScreenDimGraph(){}
    public static ScreenDimService create(String path,Supplier<Context> context,Supplier<DisplayManager> dm,BooleanSupplier selected,Runnable focus,Function<String[],String> shell){
        return new ScreenDimService(new ScreenDimDomain(new BrightnessDomain(new BrightnessBackupFile(Paths.get(path))),
            new AndroidScreenBrightnessRepository(context,dm,selected,focus,shell)));
    }
}
