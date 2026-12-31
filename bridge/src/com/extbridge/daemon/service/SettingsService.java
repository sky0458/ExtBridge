package com.extbridge.daemon.service;

import com.extbridge.daemon.domain.SettingsDomain;
import java.util.Map;

public final class SettingsService {
    private final SettingsDomain domain;
    public SettingsService(SettingsDomain domain){this.domain=domain;}
    public SettingsDomain.Config load(SettingsDomain.Config defaults){return domain.load(defaults);}
    public void save(SettingsDomain.Config conf){domain.save(conf);}
    public SettingsDomain.Rules loadRules(){return domain.loadRules();}
    public void saveRules(Map<String,Integer> rules){domain.saveRules(rules);}
}
