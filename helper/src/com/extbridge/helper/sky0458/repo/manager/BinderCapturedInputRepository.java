package com.extbridge.helper.sky0458.repo.manager;
import com.extbridge.helper.sky0458.model.CapturedMotionSettings;
import com.extbridge.helper.sky0458.repo.CapturedInputRepository;
import java.util.function.Supplier;
public final class BinderCapturedInputRepository implements CapturedInputRepository {
    public interface Sender {int[] send(int action,float a1,float a2,float a3);}
    private final Supplier<CapturedMotionSettings> settings;
    private final Sender sender;
    public BinderCapturedInputRepository(Supplier<CapturedMotionSettings> settings,Sender sender){this.settings=settings;this.sender=sender;}
    public CapturedMotionSettings settings(){return settings.get();}
    public int[] send(int action,float a1,float a2,float a3){return sender.send(action,a1,a2,a3);}
}
