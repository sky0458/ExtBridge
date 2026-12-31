package com.extbridge.helper.sky0458.app;
import com.extbridge.helper.sky0458.controller.CapturedPointerController;
import com.extbridge.helper.sky0458.domain.CapturedMotionDomain;
import com.extbridge.helper.sky0458.model.CapturedMotionSettings;
import com.extbridge.helper.sky0458.repo.manager.BinderCapturedInputRepository;
import com.extbridge.helper.sky0458.service.CapturedInputService;
import java.util.function.Supplier;
public final class CapturedInputGraph {
    private CapturedInputGraph(){}
    public static CapturedPointerController create(Supplier<CapturedMotionSettings> settings){
        return new CapturedPointerController(new CapturedInputService(new CapturedMotionDomain(new BinderCapturedInputRepository(settings,com.extbridge.helper.sky0458.repo.manager.LegacyInputWireRepository::sendCapturedMirrorMouse))));
    }
}
