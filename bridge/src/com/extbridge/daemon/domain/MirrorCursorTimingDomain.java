package com.extbridge.daemon.domain;
/** Legacy cursor overlay cadence; idle values are logical timer observations. */
public final class MirrorCursorTimingDomain{
    private MirrorCursorTimingDomain(){}
    public static long hideDelay(long idle,boolean gestureActive){return gestureActive?3000L:(idle>=7800L?0L:Math.max(500L,8000L-idle));}
    public static int pollDelay(long idle){return idle<500L?16:(idle<2000L?50:150);}
}
