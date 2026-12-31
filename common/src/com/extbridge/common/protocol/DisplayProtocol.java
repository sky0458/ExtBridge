package com.extbridge.common.protocol;

/** Existing 10..44/99 unchanged. Optional versioned extension; no implicit fallback. */
public final class DisplayProtocol {
    private DisplayProtocol() {}
    public static final int VERSION = 2;
    public static final int CATALOG = 100;
    public static final int SELECT_LEGACY = 101;
    public static final int SUSPEND_LEGACY = 102;
    public static final int MAX_DISPLAYS = 128;
}
