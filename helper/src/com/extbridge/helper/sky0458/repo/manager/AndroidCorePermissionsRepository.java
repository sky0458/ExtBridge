package com.extbridge.helper.sky0458.repo.manager;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import com.extbridge.helper.sky0458.repo.CorePermissionsRepository;
import java.util.function.BooleanSupplier;
public final class AndroidCorePermissionsRepository implements CorePermissionsRepository<Context>{
    private final BooleanSupplier a11y;
    public AndroidCorePermissionsRepository(BooleanSupplier a11y){this.a11y=a11y;}
    public boolean notifRuntimeDenied(Context c){return Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED;}
    public boolean notificationsEnabled(Context c){
        Object s=c.getSystemService(Context.NOTIFICATION_SERVICE);
        return Build.VERSION.SDK_INT<24||!(s instanceof NotificationManager)||((NotificationManager)s).areNotificationsEnabled();
    }
    public boolean notificationRationale(Context c){return c instanceof Activity&&((Activity)c).shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS");}
    public boolean overlayAllowed(Context c){return Settings.canDrawOverlays(c);}
    public boolean accessibilityRunning(){return a11y.getAsBoolean();}
    public int accessibilityEnabled(Context c){return Settings.Secure.getInt(c.getContentResolver(),Settings.Secure.ACCESSIBILITY_ENABLED,0);}
    public String enabledAccessibilityServices(Context c){return Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);}
    public String packageName(Context c){return c.getPackageName();}
}
