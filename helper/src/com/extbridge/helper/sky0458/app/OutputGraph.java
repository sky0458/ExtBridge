package com.extbridge.helper.sky0458.app;

import android.app.Activity;
import android.hardware.display.DisplayManager;
import com.extbridge.common.domain.DisplayCatalog;
import com.extbridge.common.repo.manager.AndroidScreenRepository;
import com.extbridge.common.repo.manager.OwnedDisplays;
import com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository;
import com.extbridge.helper.sky0458.controller.OutputController;
import com.extbridge.helper.sky0458.domain.OutputDomain;
import com.extbridge.helper.sky0458.repo.manager.BinderDisplayRepository;
import com.extbridge.helper.sky0458.service.OutputService;

/** Composition only. Android APIs/adapters are not part of domain/service state. */
public final class OutputGraph {
    private OutputGraph() {}
    public static OutputController create(Activity activity) {
        DisplayManager dm=activity.getSystemService(DisplayManager.class);
        int local=activity.getDisplay()==null?0:activity.getDisplay().getDisplayId();
        return new OutputController(activity,dm,new OutputService(
                new DisplayCatalog(new AndroidScreenRepository(dm,new OwnedDisplays(),local)),
                new OutputDomain(new BinderDisplayRepository(BinderConnectionRepository::getService,BinderConnectionRepository.BINDER_DESC))));
    }
}
