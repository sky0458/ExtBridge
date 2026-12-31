package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.ActivationPreferenceFlag;
public interface ActivationPreferences {
    boolean enabled(ActivationPreferenceFlag flag);
    void set(ActivationPreferenceFlag flag,boolean enabled);
}
