package com.extbridge.daemon.domain;
import com.extbridge.daemon.model.LegacySnapshotSink;
import com.extbridge.daemon.repo.LegacyGraphicsCommands;
public final class LegacyGraphicsCommandDomain<Buffer> {
    private final LegacyGraphicsCommands<Buffer> repo;
    public LegacyGraphicsCommandDomain(LegacyGraphicsCommands<Buffer> repo){this.repo=repo;}
    public byte[] wallpaper(boolean force){return repo.wallpaper(force);}
    public void snapshot(int tid,String pkg,int flags,LegacySnapshotSink<Buffer> sink){repo.snapshot(tid,pkg,flags,sink);}
}
