package com.extbridge.daemon.repo.manager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.SigningInfo;
import android.content.pm.Signature;
import android.os.SystemClock;
import com.extbridge.daemon.repo.HelperIdentityRepository;
import java.util.function.Supplier;
public final class AndroidHelperIdentityRepository implements HelperIdentityRepository {
    public static final String PACKAGE="com.extbridge.helper.sky0458";
    private final Supplier<Context> context;
    public AndroidHelperIdentityRepository(Supplier<Context> context){this.context=context;}
    public boolean available(){return context.get()!=null;}
    public int currentUid() throws Exception {return context.get().getPackageManager().getPackageUid(PACKAGE,0);}
    public long uptimeMillis(){return SystemClock.uptimeMillis();}
    public byte[] soleSigner() throws Exception {
        android.content.pm.PackageInfo pi=context.get().getPackageManager().getPackageInfo(PACKAGE,PackageManager.GET_SIGNING_CERTIFICATES);
        SigningInfo si=pi!=null?pi.signingInfo:null;
        if(si==null||si.hasMultipleSigners())return null;
        Signature[] sigs=si.getApkContentsSigners();
        if(sigs==null||sigs.length!=1||sigs[0]==null)return null;
        return sigs[0].toByteArray();
    }
}
