package com.extbridge.daemon.app;
import java.nio.file.Paths;
import com.extbridge.daemon.domain.SettingsDomain;
import com.extbridge.daemon.repo.database.FileSettingsRepository;
import com.extbridge.daemon.service.SettingsService;

public final class SettingsGraph {
    private SettingsGraph(){}
    public static SettingsService create(String config,String rules){
        return new SettingsService(new SettingsDomain(new FileSettingsRepository(Paths.get(config),Paths.get(rules)),new SettingsDomain.DisplayValidation(){
            public boolean validDims(int w,int h){return com.extbridge.common.domain.DisplaySettings.validDims(w,h);}
            public float clampFps(float fps,float fallback){return com.extbridge.common.domain.DisplaySettings.clampFps(fps,fallback);}
            public int normalizeRotation(int rotation){return com.extbridge.common.domain.DisplaySettings.normalizeRotation(rotation);}
        }));
    }
}
