package com.extbridge.daemon.app;
import java.nio.file.Paths;
import com.extbridge.daemon.domain.BrightnessDomain;
import com.extbridge.daemon.repo.database.BrightnessBackupFile;
import com.extbridge.daemon.service.BrightnessService;
public final class BrightnessGraph {
    private BrightnessGraph(){}
    public static BrightnessService create(String path){return new BrightnessService(new BrightnessDomain(new BrightnessBackupFile(Paths.get(path))));}
}
