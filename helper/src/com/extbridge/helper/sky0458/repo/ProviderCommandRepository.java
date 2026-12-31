package com.extbridge.helper.sky0458.repo;
public interface ProviderCommandRepository<B,C>{
    boolean stopping();
    boolean matchesLiveDescriptor(B binder);
    void installBinder(B binder);
    void ensureStarted(C context);
    void refresh(C context);
    void broadcastSync(C context);
    void edgeCapture(boolean entered);
}
