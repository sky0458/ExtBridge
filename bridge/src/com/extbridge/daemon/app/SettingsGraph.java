package com.extbridge.daemon.app;
import java.nio.file.Paths;
import com.extbridge.daemon.domain.SettingsDomain;
import com.extbridge.daemon.repo.database.FileSettingsRepository;
import com.extbridge.daemon.service.SettingsService;

public final class SettingsGraph {
    private SettingsGraph(){}
    public static SettingsService create(String config,String rules){
        return new SettingsService(new SettingsDomain(new FileSettingsRepository(Paths.get(config),Paths.get(rules))));
    }
}
