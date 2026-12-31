package com.extbridge.helper.sky0458.repo;
public interface CorePermissionsRepository<C>{
    boolean notifRuntimeDenied(C c);
    boolean notificationsEnabled(C c);
    boolean notificationRationale(C c);
    boolean overlayAllowed(C c);
    boolean accessibilityRunning();
    int accessibilityEnabled(C c);
    String enabledAccessibilityServices(C c);
    String packageName(C c);
}
