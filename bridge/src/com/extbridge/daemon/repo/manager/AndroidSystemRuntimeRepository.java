package com.extbridge.daemon.repo.manager;
import android.app.ActivityOptions;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import java.lang.reflect.Method;
import java.util.function.*;
import com.extbridge.daemon.repo.SystemRuntimeRepository;
/** Android privileged operations only; no independent policy or cached state. */
public final class AndroidSystemRuntimeRepository implements SystemRuntimeRepository{
    private final Supplier<Context> context;
    private final Supplier<Object> atm;
    private final Supplier<Method> start;
    private final IntSupplier displayId,verifiedUid;
    private final BooleanSupplier dimmed;
    private final IntPredicate dim;
    private final Function<String[],String> shell;
    public AndroidSystemRuntimeRepository(Supplier<Context> context,Supplier<Object> atm,Supplier<Method> start,IntSupplier displayId,
            IntSupplier verifiedUid,BooleanSupplier dimmed,IntPredicate dim,Function<String[],String> shell){
        this.context=context;this.atm=atm;this.start=start;this.displayId=displayId;this.verifiedUid=verifiedUid;this.dimmed=dimmed;this.dim=dim;this.shell=shell;
    }
    public long uptime(){return SystemClock.uptimeMillis();}
    public String command(String... args){return shell.apply(args);}
    public boolean wifiEnabled(){WifiManager wm=(WifiManager)context.get().getSystemService(Context.WIFI_SERVICE);return wm!=null&&wm.isWifiEnabled();}
    public boolean bluetoothEnabled(){BluetoothAdapter ba=BluetoothAdapter.getDefaultAdapter();return ba!=null&&ba.isEnabled();}
    public boolean airplaneEnabled(){return Settings.Global.getInt(context.get().getContentResolver(),Settings.Global.AIRPLANE_MODE_ON,0)==1;}
    public boolean powerSaveEnabled(){PowerManager pm=(PowerManager)context.get().getSystemService(Context.POWER_SERVICE);return pm!=null&&pm.isPowerSaveMode();}
    public boolean screenDimmed(){return dimmed.getAsBoolean();}
    public boolean setScreenDim(int arg){return dim.test(arg);}
    public ToggleControl wifiControl(){
        WifiManager wm=(WifiManager)context.get().getSystemService(Context.WIFI_SERVICE);
        return new ToggleControl(){
            public boolean enabled(){return wm!=null&&wm.isWifiEnabled();}
            public void set(boolean target){command("cmd","wifi","set-wifi-enabled",target?"enabled":"disabled");}
        };
    }
    public ToggleControl bluetoothControl(){
        BluetoothAdapter ba=BluetoothAdapter.getDefaultAdapter();
        return new ToggleControl(){
            public boolean enabled(){return ba!=null&&ba.isEnabled();}
            public void set(boolean target){command("cmd","bluetooth_manager",target?"enable":"disable");}
        };
    }
    public void setAirplane(boolean target){command("cmd","connectivity","airplane-mode",target?"enable":"disable");}
    public ToggleControl powerControl(){
        PowerManager pm=(PowerManager)context.get().getSystemService(Context.POWER_SERVICE);
        return new ToggleControl(){
            public boolean enabled(){return pm!=null&&pm.isPowerSaveMode();}
            public void set(boolean target){
                boolean done=false;
                if(pm!=null){
                    try{
                        Object res=PowerManager.class.getMethod("setPowerSaveModeEnabled",boolean.class).invoke(pm,target);
                        done=!(res instanceof Boolean)||(Boolean)res;
                    }catch(Throwable ignored){}
                }
                if(!done)Settings.Global.putInt(context.get().getContentResolver(),"low_power",target?1:0);
            }
        };
    }
    public int virtualDisplayId(){return displayId.getAsInt();}
    public void launchSettings(String action,int targetDid)throws Exception{
        Intent i=new Intent(action);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ActivityOptions opts=ActivityOptions.makeBasic();opts.setLaunchDisplayId(targetDid);
        start.get().invoke(atm.get(),null,"com.android.shell",null,i,null,null,null,0,0,null,opts.toBundle());
    }
    public int verifiedHelperUid(){return verifiedUid.getAsInt();}
    public boolean grantWidget(){
        try {
            Class<?> sm = Class.forName("android.os.ServiceManager");
            IBinder awB = (IBinder) sm.getMethod("getService", String.class).invoke(null, "appwidget");
            if (awB == null) return false;
            Class<?> iawStub = Class.forName("com.android.internal.appwidget.IAppWidgetService$Stub");
            Object aw = iawStub.getMethod("asInterface", IBinder.class).invoke(null, awB);
            if (aw == null) return false;
            aw.getClass().getMethod("setBindAppWidgetPermission", String.class, int.class, boolean.class)
                    .invoke(aw, "com.extbridge.helper.sky0458", 0, true);
            Object has = aw.getClass().getMethod("hasBindAppWidgetPermission", String.class, int.class)
                    .invoke(aw, "com.extbridge.helper.sky0458", 0);
            return (has instanceof Boolean) && (Boolean) has;
        } catch (Throwable ignored) {
            return false;
        }

    }
}
