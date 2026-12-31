package com.extbridge.daemon.repo;
public interface BrightnessBackupRepository {
    boolean exists();
    String read();
    boolean write(String line);
    boolean clear();
}
