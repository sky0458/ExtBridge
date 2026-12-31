package com.extbridge.helper.sky0458.app;

import android.app.Application;
import android.content.Context;
import com.extbridge.helper.sky0458.controller.BridgeClient;
import com.extbridge.helper.sky0458.domain.LegacyClientDomain;
import com.extbridge.helper.sky0458.repo.manager.AndroidLegacyClientRepository;
import com.extbridge.helper.sky0458.service.LegacyClientService;

/** Install the actual typed client before Android creates the app's providers. */
public final class HelperApplication extends Application {
    @Override protected void attachBaseContext(Context base){
        super.attachBaseContext(base);
        BridgeClient.install(new LegacyClientService<>(new LegacyClientDomain<>(new AndroidLegacyClientRepository())));
    }
}
