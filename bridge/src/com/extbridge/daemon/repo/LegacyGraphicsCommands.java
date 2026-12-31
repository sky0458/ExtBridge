package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.LegacySnapshotSink;
public interface LegacyGraphicsCommands<Buffer> {
    byte[] wallpaper(boolean force);
    void snapshot(int reqTid,String pkg,int modeFlag,LegacySnapshotSink<Buffer> sink);
}
