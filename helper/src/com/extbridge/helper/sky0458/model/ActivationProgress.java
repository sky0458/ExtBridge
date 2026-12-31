package com.extbridge.helper.sky0458.model;
import com.extbridge.helper.sky0458.model.ActivationState.Phase;
public interface ActivationProgress {
    void phase(Phase phase);
    void step(String message);
    void result(boolean success,String message);
    void requireActive();
}
