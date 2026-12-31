package com.extbridge.helper.sky0458.controller;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import com.extbridge.common.service.PeerTrustService;
import com.extbridge.helper.sky0458.model.ProviderReply;
import com.extbridge.helper.sky0458.service.ProviderCommandService;
/** Android Bundle codec and original trusted provider entry. */
public class BridgeProviderEntry extends ContentProvider {
    private static final Binder sProcToken=new Binder();
    private static ProviderCommandService<IBinder,Context> service;
    public static void install(ProviderCommandService<IBinder,Context> value){service=java.util.Objects.requireNonNull(value);}
    @Override public boolean onCreate(){return true;}
    @Override public Bundle call(String method,String arg,Bundle extras){
        if(!PeerTrustService.providerCaller(Binder.getCallingUid(),android.os.Process.myUid()))return reply(ProviderReply.DENIED);
        if("setBinder".equals(method)&&extras!=null)return reply(service.setBinder(getContext(),()->extras.getBinder("cb")));
        if("syncState".equals(method))return reply(service.syncState(getContext()));
        if("mirEdgeCapture".equals(method)&&extras!=null)return reply(service.edgeCapture(()->extras.getBoolean("enter",true)));
        return new Bundle();
    }
    private static Bundle reply(ProviderReply result){
        Bundle b=new Bundle();
        if(result!=ProviderReply.EMPTY)b.putBoolean("ok",result!=ProviderReply.DENIED);
        if(result==ProviderReply.OK_WITH_PROCESS_TOKEN)b.putBinder("proc",sProcToken);
        return b;
    }
    @Override public Cursor query(Uri u, String[] p, String s, String[] sa, String so) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] sa) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] sa) { return 0; }
}
