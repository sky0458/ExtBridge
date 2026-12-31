package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.ActivationPreferences;
import com.extbridge.helper.sky0458.model.ActivationPreferenceFlag;
/** Old persisted flags retain keys/defaults; not authorization to launch a new route. */
public final class ActivationPreferencesDomain {
    private final ActivationPreferences repo;
    public ActivationPreferencesDomain(ActivationPreferences repo){this.repo=repo;}
    public boolean enabled(ActivationPreferenceFlag flag){return repo.enabled(flag);}
    public void set(ActivationPreferenceFlag flag,boolean enabled){repo.set(flag,enabled);}
}
