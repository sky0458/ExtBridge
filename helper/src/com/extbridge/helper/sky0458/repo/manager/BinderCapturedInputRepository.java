package com.extbridge.helper.sky0458.repo.manager;
import com.extbridge.helper.sky0458.model.CapturedMotionSettings;
import com.extbridge.helper.sky0458.repo.CapturedInputRepository;
import java.util.function.Supplier;
public final class BinderCapturedInputRepository implements CapturedInputRepository {
    private final Supplier<CapturedMotionSettings> settings;
    public BinderCapturedInputRepository(Supplier<CapturedMotionSettings> settings){this.settings=settings;}
    public CapturedMotionSettings settings(){return settings.get();}
    public int[] send(int action,float a1,float a2,float a3){return LegacyInputWireRepository.sendCapturedMirrorMouse(action,a1,a2,a3);}
}
