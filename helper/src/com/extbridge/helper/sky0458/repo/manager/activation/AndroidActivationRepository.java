package com.extbridge.helper.sky0458.repo.manager.activation;
import android.content.Context;
import com.extbridge.helper.sky0458.model.*;
import com.extbridge.helper.sky0458.repo.PrivilegedActivationRepository;
import rikka.shizuku.Shizuku;
import android.content.pm.PackageManager;
import java.io.File;
import java.util.function.Supplier;

/** Real platform IO; no user-flow decision or UI string assembly. */
public final class AndroidActivationRepository implements PrivilegedActivationRepository {
    private final Context ctx;
    private final Supplier<DiscoveryEndpoints> endpoints;
    private final Runnable connected,check,requestBinder;
    private final java.util.function.BooleanSupplier binderConnected;
    private final LocalNetworkRepository addresses=new LocalNetworkRepository();
    private final com.extbridge.helper.sky0458.repo.ActivationPreferences prefs;
    public AndroidActivationRepository(Context ctx,Supplier<DiscoveryEndpoints> endpoints,Runnable connected,Runnable check,com.extbridge.helper.sky0458.repo.ActivationPreferences prefs,Runnable requestBinder,java.util.function.BooleanSupplier binderConnected){
        this.ctx=ctx.getApplicationContext();this.prefs=prefs;this.requestBinder=requestBinder;this.binderConnected=binderConnected;this.endpoints=endpoints;this.connected=connected;this.check=check;
    }
    public String localIpv4(){return addresses.localIpv4();}
    public boolean ownsNumericAddress(String a){return addresses.ownsNumericAddress(a);}
    public boolean nativeAvailable(){File f=NativeAdbProcess.getAdbFile(ctx);return f.exists()&&f.canExecute();}
    private ActivationCommandResult adb(long timeout,String... args){check.run();return NativeAdbProcess.runAdb(ctx,timeout,args);}
    public ActivationCommandResult startAdbServer(long timeout){return adb(timeout,"start-server");}
    public ActivationCommandResult pair(String target,String code){return adb(15000,"pair",target,code);}
    public ActivationCommandResult connect(String target,long timeout){return adb(timeout,"connect",target);}
    public String[] stageArtifact(){check.run();return DaemonArtifactRepository.stageBridgeJarWithSha256(ctx);}
    public String artifactSha(){return DaemonArtifactRepository.computeAssetJarSha256(ctx);}
    public boolean stageValid(String path){File f=new File(path);return f.isFile()&&f.length()>0;}
    public String newRemoteStagePath(){return "/data/local/tmp/extb_sky0458_"+BootstrapCommands.randomHex16()+".jar";}
    private int userId(){return Math.max(0,android.os.Process.myUid()/100000);}
    public ActivationCommandResult pushArtifact(String target,String local,String remote){return adb(15000,"-s",target,"push",local,remote);}
    public ActivationCommandResult pipeArtifact(String target,String local,String remote){
        check.run();
        return NativeAdbProcess.runAdbWithStdinFile(ctx,15000,new File(local),"-s",target,"shell",
                "rm -f '"+remote+"' 2>/dev/null; umask 022; set -C; cat > '"+remote+"'");
    }
    public ActivationCommandResult launchAdbDaemon(String target,String remote,boolean pushed,String expectedSha){
        String fallback=BootstrapCommands.buildMultiApkUnzipFallback(userId(),"'"+remote+"'");
        String script=(pushed?("if [ ! -f '"+remote+"' ] || [ -L '"+remote+"' ] || [ ! -s '"+remote+"' ]; then "+
                "rm -f '"+remote+"' 2>/dev/null; "+fallback+"; fi; "):
                ("rm -f '"+remote+"' 2>/dev/null; "+fallback+"; "))
                +BootstrapCommands.buildShellSwapAndLaunchScript("'"+remote+"'",expectedSha);
        return adb(24000,"-s",target,"shell",script);
    }
    public void discardAdbStage(String target,String remote){adb(2000,"-s",target,"shell","rm -f '"+remote+"' 2>/dev/null");}
    public void closeWifiAdb(String target){adb(2500,"-s",target,"shell","settings put global adb_wifi_enabled 0");}
    public boolean autoCloseWifiAdb(){return prefs.enabled(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_CLOSE_WIFI_ADB);}
    public DiscoveryEndpoints discovery(){return endpoints.get();}
    public void stopPrivateAdb(){
        if(nativeAvailable()){
            try{NativeAdbProcess.runAdb(ctx,1500,"disconnect");}catch(Throwable ignored){}
            try{NativeAdbProcess.runAdb(ctx,2500,"kill-server");}catch(Throwable ignored){}
        }
        try{File file=NativeAdbProcess.getPrivateAdbSocketFile(ctx);if(file.exists())file.delete();}catch(Throwable ignored){}
    }
    public void requestBinder(){check.run();requestBinder.run();}
    public boolean binderConnected(){return binderConnected.getAsBoolean();}
    public void onConnected(){connected.run();}
    public String rootDiagnostic(){check.run();return NativeAdbProcess.runSu(3000,"tail -n 8 /data/local/tmp/extbridge_sky0458.log 2>/dev/null").output;}
    public String shizukuDiagnostic(){check.run();return ShizukuShellProcess.execShell(3000,null,"tail -n 8 /data/local/tmp/extbridge_sky0458.log 2>/dev/null").output;}
    public long now(){return System.currentTimeMillis();}
    public void sleep(long millis)throws InterruptedException{Thread.sleep(millis);}
    public boolean shizukuAlive(){try{return Shizuku.getBinder()!=null&&Shizuku.pingBinder();}catch(Throwable e){return false;}}
    public boolean shizukuPreV11(){try{return Shizuku.isPreV11();}catch(Throwable e){return false;}}
    public boolean shizukuGranted(){try{return Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED;}catch(Throwable e){return false;}}
    public ArtifactBytes readArtifactBytes(){check.run();return DaemonArtifactRepository.readBytes(ctx);}
    public ActivationCommandResult rootLaunch(String localStage,String expectedSha){
        check.run();return NativeAdbProcess.runSu(25000,BootstrapCommands.rootScript(localStage,expectedSha,userId(),newRemoteStagePath()));
    }
    public ActivationCommandResult shizukuStage(String remote,byte[] jar){
        check.run();return ShizukuShellProcess.execShell(15000,jar,BootstrapCommands.shizukuStageScript(remote));
    }
    public ActivationCommandResult shizukuLaunch(String remote,String sha,boolean staged){
        check.run();return ShizukuShellProcess.execShell(25000,null,BootstrapCommands.shizukuLaunchScript(remote,sha,staged,userId()));
    }
    public void discardShizukuStage(String remote){check.run();ShizukuShellProcess.execShell(2000,null,"rm -f '"+remote+"' 2>/dev/null");}
    public void enableAutoRoot(){check.run();prefs.set(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_ROOT,true);}
    public void enableAutoShizuku(){check.run();prefs.set(com.extbridge.helper.sky0458.model.ActivationPreferenceFlag.AUTO_SHIZUKU,true);}
}
