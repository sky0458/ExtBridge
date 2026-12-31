package com.extbridge.helper.sky0458.model;

public class LegacyTaskRecord {
    public int taskId;
    public String pkg;
    public int flags;
    public boolean onExt() { return (flags & 1) != 0; }
    public boolean isRunning() { return (flags & 2) != 0; }
    public boolean isTopExt() { return (flags & 4) != 0; }
    public boolean isFreeform() { return (flags & 8) != 0; }
    public boolean isInSplit() { return (flags & 16) != 0; }
}
