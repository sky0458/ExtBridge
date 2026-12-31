package com.extbridge.daemon.repo;
import java.util.List;
public interface SettingsRepository {
    String readConfig();
    /** null means absent; empty list is an existing empty config. */
    List<String> readAppRules();
    void writeConfig(String contents);
    void writeAppRules(String contents);
}
