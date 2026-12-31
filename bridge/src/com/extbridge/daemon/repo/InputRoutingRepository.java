package com.extbridge.daemon.repo;
import java.util.function.Consumer;
import com.extbridge.daemon.model.ExternalInputDevice;
public interface InputRoutingRepository{
    boolean available();
    boolean removeAvailable();boolean addAvailable();
    boolean validTarget();String uniqueId();
    void visitDevices(Consumer<ExternalInputDevice> visitor);
    boolean cursorDevicePresent();
    boolean bind(String descriptor,String uniqueId);boolean unbind(String descriptor);
    int mirrorMode();int desktopId();long uptime();boolean schedulerAvailable();
    void localImePolicy(int displayId);void focus(int displayId);void post(Runnable task);void notifyHelper();
}
