package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import android.content.ClipData;
import android.content.ClipboardManager;
import com.extbridge.helper.sky0458.repo.TouchpadRepository;
public final class AndroidTouchpadRepository implements TouchpadRepository<Context>{
    private final Backend<Context> backend;
    public AndroidTouchpadRepository(Backend<Context> b){backend=b;}
    public Backend<Context> backend(){return backend;}
    public void copyText(Context ctx,String text){
        Object service=ctx.getSystemService(Context.CLIPBOARD_SERVICE);
        if(service instanceof ClipboardManager)((ClipboardManager)service).setPrimaryClip(ClipData.newPlainText("extbridge",text));
    }
}
