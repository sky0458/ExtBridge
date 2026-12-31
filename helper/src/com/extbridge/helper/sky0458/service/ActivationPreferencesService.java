package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.ActivationPreferencesDomain;
import com.extbridge.helper.sky0458.model.ActivationPreferenceFlag;
public final class ActivationPreferencesService {
    private final ActivationPreferencesDomain domain;
    public ActivationPreferencesService(ActivationPreferencesDomain domain){this.domain=domain;}
    public boolean enabled(ActivationPreferenceFlag flag){return domain.enabled(flag);}
    public void set(ActivationPreferenceFlag flag,boolean value){domain.set(flag,value);}
}
