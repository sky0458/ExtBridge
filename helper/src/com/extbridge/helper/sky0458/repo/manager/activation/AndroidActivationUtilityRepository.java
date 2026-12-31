package com.extbridge.helper.sky0458.repo.manager.activation;
import android.content.Context;
import com.extbridge.helper.sky0458.repo.ActivationUtilityRepository;
import java.io.File;
public final class AndroidActivationUtilityRepository implements ActivationUtilityRepository<Context> {
    public boolean nativeAdbAvailable(Context ctx){
        File f=NativeAdbProcess.getAdbFile(ctx);
        return f.exists()&&f.canExecute();
    }
    public void stopPrivateAdb(Context ctx){
        if(ctx==null)return;
        if(nativeAdbAvailable(ctx)){
            try{NativeAdbProcess.runAdb(ctx,1500,"disconnect");}catch(Throwable ignored){}
            try{NativeAdbProcess.runAdb(ctx,2500,"kill-server");}catch(Throwable ignored){}
        }
        try{
            File sock=NativeAdbProcess.getPrivateAdbSocketFile(ctx);
            if(sock.exists())sock.delete();
        }catch(Throwable ignored){}
    }
    public String buildPcAdbCommand(){return BootstrapCommands.buildPcAdbCommand();}
    public String buildDaemonBootstrapScript(String staged,String sha,int userId){return BootstrapCommands.buildDaemonBootstrapScript(staged,sha,userId);}
    public boolean hasSuBinaryHint(){return NativeAdbProcess.hasSuBinaryHint();}
}
