package com.sky0458.extbridge.fixture;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.os.*;
import android.widget.*;

/**
 * Test-only independent owner. Public own-content VirtualDisplay, no capture permission or hidden API.
 * OS restriction/denial is a negative fixture, never falsely reported as a cross-app positive.
 */
public final class ProducerActivity extends Activity {
    private int width=1280,height=720,dpi=160;
    private ImageReader reader;
    private VirtualDisplay display;
    private HandlerThread thread;
    private TextView status;
    private ImageView preview;
    private volatile long generation;
    private long lastFrame;
    private Bitmap shown;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);
        status=new TextView(this);status.setText("No fixture. Tap Create; use split screen to keep producer alive.");
        Button start=new Button(this);start.setText("Create public Presentation-only fixture");
        Button resize=new Button(this);resize.setText("Resize same display ID (1280x720 / 960x540)");
        Button stop=new Button(this);stop.setText("Release fixture");
        preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        layout.addView(status);layout.addView(start);layout.addView(resize);layout.addView(stop);
        layout.addView(preview,new LinearLayout.LayoutParams(-1,0,1));setContentView(layout);
        start.setOnClickListener(v->create());resize.setOnClickListener(v->resize());stop.setOnClickListener(v->release());
    }

    private ImageReader newReader(int frameWidth,int frameHeight,long token){
        ImageReader next=ImageReader.newInstance(frameWidth,frameHeight,PixelFormat.RGBA_8888,3);
        next.setOnImageAvailableListener(source->{
            try(Image image=source.acquireLatestImage()){
                if(image==null||token!=generation)return;
                long now=SystemClock.uptimeMillis();
                if(now-lastFrame<200)return;lastFrame=now;
                Image.Plane plane=image.getPlanes()[0];
                if(plane.getPixelStride()!=4)return;
                java.nio.ByteBuffer pixels=java.nio.ByteBuffer.allocateDirect(frameWidth*frameHeight*4);
                java.nio.ByteBuffer src=plane.getBuffer();byte[] row=new byte[frameWidth*4];
                for(int y=0;y<frameHeight;y++){
                    src.position(y*plane.getRowStride());
                    if(src.remaining()<row.length)return;
                    src.get(row);pixels.put(row);
                }
                pixels.flip();
                Bitmap frame=Bitmap.createBitmap(frameWidth,frameHeight,Bitmap.Config.ARGB_8888);
                frame.copyPixelsFromBuffer(pixels);
                runOnUiThread(()->{
                    if(generation!=token||isDestroyed()){frame.recycle();return;}
                    Bitmap old=shown;shown=frame;preview.setImageBitmap(frame);if(old!=null)old.recycle();
                });
            }catch(RuntimeException ignored){}
        },new Handler(thread.getLooper()));
        return next;
    }
    private void create(){
        release();final long token=++generation;lastFrame=0;width=1280;height=720;dpi=160;
        try{
            thread=new HandlerThread("fixture-images");thread.start();
            reader=newReader(width,height,token);
            DisplayManager dm=getSystemService(DisplayManager.class);
            display=dm.createVirtualDisplay("Sky0458 ThirdParty Presentation Fixture",width,height,dpi,
                    reader.getSurface(),DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC
                            |DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION
                            |DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
            if(display==null||display.getDisplay()==null){release();status.setText("DENIED: no public virtual display.");return;}
            status.setText("Display #"+display.getDisplay().getDisplayId()+" created. Open ExtBridge 外屏选择; this preview is the actual display surface. If invisible or rejected, mark DENIED.");
        }catch(RuntimeException rejected){release();status.setText("DENIED: "+rejected.getClass().getSimpleName());}
    }
    private void resize(){
        if(display==null||reader==null){status.setText("Create fixture first");return;}
        int oldId=display.getDisplay().getDisplayId(),oldW=width,oldH=height,oldDpi=dpi;
        int newW=width==1280?960:1280,newH=height==720?540:720,newDpi=dpi==160?180:160;
        ImageReader next=null;ImageReader old=reader;long token=++generation;lastFrame=0;
        try{
            // Build matching Surface before changing the existing display; no new VirtualDisplay.
            next=newReader(newW,newH,token);
            display.resize(newW,newH,newDpi);
            display.setSurface(next.getSurface());
            reader=next;width=newW;height=newH;dpi=newDpi;old.close();
            int currentId=display.getDisplay().getDisplayId();
            status.setText("Resize requested: #"+oldId+" -> #"+currentId+" · "+width+"x"+height+" · DPI "+dpi+
                    " · verify original ExtBridge window updates without recreation and preview returns.");
        }catch(RuntimeException failed){
            if(next!=null)next.close();
            ImageReader fallback=null;
            try{
                // Old listener belongs to previous generation: make a compatible fresh reader.
                fallback=newReader(oldW,oldH,token);
                display.resize(oldW,oldH,oldDpi);display.setSurface(fallback.getSurface());
                old.close();reader=fallback;width=oldW;height=oldH;dpi=oldDpi;
                status.setText("Resize refused; restored original display/surface");
            }catch(RuntimeException rollbackFailure){
                if(fallback!=null&&fallback!=reader)fallback.close();
                release();status.setText("Resize/rollback failed; fixture released");
            }
        }
    }
    private void release(){
        generation++;
        if(display!=null){display.release();display=null;}
        if(reader!=null){reader.close();reader=null;}
        if(thread!=null){thread.quitSafely();thread=null;}
        if(preview!=null)preview.setImageDrawable(null);
        if(shown!=null){shown.recycle();shown=null;}
        if(status!=null)status.setText("Released. ExtBridge should dismiss its old output.");
    }
    @Override protected void onDestroy(){release();super.onDestroy();}
}
