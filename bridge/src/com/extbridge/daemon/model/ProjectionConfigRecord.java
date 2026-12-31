package com.extbridge.daemon.model;
/** Immutable logical virtual configuration and old persisted UI flags. */
public final class ProjectionConfigRecord {
    public final int width,height,dpi,fullscreen,rotation,sideMode;public final float fps;public final boolean explicit;
    public ProjectionConfigRecord(int w,int h,int dpi,float fps,int fullscreen,int rotation,int sideMode,boolean explicit){
        width=w;height=h;this.dpi=dpi;this.fps=fps;this.fullscreen=fullscreen;this.rotation=rotation;this.sideMode=sideMode;this.explicit=explicit;
    }
}
