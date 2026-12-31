package com.extbridge.daemon.model;
/** Synchronous reply sink: hardware handle is marshalled before its owner closes it. */
public interface LegacySnapshotSink<Buffer> {
    void writeInt(int value);
    void writeByteArray(byte[] value);
    void writeHardwareBuffer(Buffer buffer);
}
