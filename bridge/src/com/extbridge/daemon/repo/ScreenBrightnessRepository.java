package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.BrightnessMeasurement;
import com.extbridge.daemon.model.BrightnessRecord;
public interface ScreenBrightnessRepository{
    boolean selectedExternalAccepted();
    BrightnessMeasurement measurement();
    BrightnessRecord recordBeforeDim(float observedFraction);
    int readCurrentSetting();
    void applyDim(float minimum);
    void restore(int level,int mode,float fraction);
    void restoreFocusIfNeeded();
}
