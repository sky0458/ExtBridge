package com.extbridge.daemon.app;
import android.hardware.display.DisplayManager;
import com.extbridge.common.domain.DisplayCatalog;
import com.extbridge.common.repo.manager.*;
import com.extbridge.common.service.DisplaySessionService;
import com.extbridge.daemon.controller.DisplayWireController;
import com.extbridge.daemon.domain.DisplayLeaseDomain;
import com.extbridge.daemon.repo.LegacyOutputRepository;
import com.extbridge.daemon.service.DisplayControlService;

/** Both the daemon watchdog and v2 controller share one typed catalog domain. */
public final class DisplayGraph {
    public final DisplaySessionService session;
    public final DisplayWireController wire;
    public DisplayGraph(DisplayManager dm,OwnedDisplays owned,long epoch,LegacyOutputRepository engine){
        DisplayCatalog catalog=new DisplayCatalog(new AndroidScreenRepository(dm,owned,0));
        session=new DisplaySessionService(catalog);
        wire=new DisplayWireController(new DisplayControlService(new DisplayLeaseDomain(epoch,catalog,engine)));
    }
}
