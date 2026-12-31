package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.DiscoveryEndpoints;
public interface ActivationUiRepository<C>{
    C applicationContext(C context);
    void post(Runnable task);
    void logFailure(String tag,String message);
    int userId();
    void show(C context,String text,DiscoveryEndpoints endpoints);
    void cancel(C context);
}
