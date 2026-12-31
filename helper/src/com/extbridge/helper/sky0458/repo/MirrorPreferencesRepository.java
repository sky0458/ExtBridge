package com.extbridge.helper.sky0458.repo;
import java.util.Map;
public interface MirrorPreferencesRepository {
    String string(String key,String fallback);
    int integer(String key,int fallback);
    boolean bool(String key,boolean fallback);
    void write(Map<String,Object> changes);
}
