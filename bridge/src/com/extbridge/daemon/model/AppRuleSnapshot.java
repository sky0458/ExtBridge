package com.extbridge.daemon.model;
import java.util.Map;
public final class AppRuleSnapshot{
    public final Map<String,Integer> entries;public final boolean rewrite;
    public AppRuleSnapshot(Map<String,Integer> entries,boolean rewrite){this.entries=entries;this.rewrite=rewrite;}
}
