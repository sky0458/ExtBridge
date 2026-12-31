package com.extbridge.daemon.app;
import android.content.Context;
import java.util.function.*;
import com.extbridge.daemon.domain.MirrorTelemetryDomain;
import com.extbridge.daemon.repo.manager.AndroidMirrorTelemetryRepository;
import com.extbridge.daemon.service.MirrorTelemetryService;
public final class MirrorTelemetryGraph{
    private MirrorTelemetryGraph(){}
    public static MirrorTelemetryService create(Supplier<Context> context,Supplier<String> bluetoothName,Function<String[],String> shell){
        return new MirrorTelemetryService(new MirrorTelemetryDomain(new AndroidMirrorTelemetryRepository(context,bluetoothName,shell)));
    }
}
