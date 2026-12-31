package com.extbridge.daemon.service;
import com.extbridge.daemon.model.LegacySnapshotSink;
import com.extbridge.daemon.domain.LegacyGraphicsCommandDomain;
public final class LegacyGraphicsCommandService<Buffer> {
    private final LegacyGraphicsCommandDomain<Buffer> domain;
    public LegacyGraphicsCommandService(LegacyGraphicsCommandDomain<Buffer> domain){this.domain=domain;}
    public byte[] wallpaper(boolean force){return domain.wallpaper(force);}
    public void snapshot(int tid,String pkg,int flags,LegacySnapshotSink<Buffer> sink){domain.snapshot(tid,pkg,flags,sink);}
}
