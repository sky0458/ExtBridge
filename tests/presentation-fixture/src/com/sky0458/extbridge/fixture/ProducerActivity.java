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
 * Test-only independent owner. No screen-capture permission, no MediaProjection, no hidden API.
 * If the OS restricts this public PRESENTATION display to its creator or rejects creation,
 * record DENIED. Do not treat it as a cross-app positive.
 */
public final class ProducerActivity extends Activity {
    private final int width=1280,height=720,dpi=160;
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
        Button stop=new Button(this);stop.setText("Release fixture");
        preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        layout.addView(status);layout.addView(start);layout.addView(stop);
        layout.addView(preview,new LinearLayout.LayoutParams(-1,0,1));setContentView(layout);
        start.setOnClickListener(v->create());stop.setOnClickListener(v->release());
    }
    private void create(){
        release();final long token=++generation;lastFrame=0;
        try{
            thread=new HandlerThread("fixture-images");thread.start();
            Handler handler=new Handler(thread.getLooper());
            reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,3);
            reader.setOnImageAvailableListener(source->{
                try(Image image=source.acquireLatestImage()){
                    if(image==null||token!=generation)return;
                    long now=SystemClock.uptimeMillis();
                    if(now-lastFrame<200)return;lastFrame=now;
                    Image.Plane plane=image.getPlanes()[0];
                    if(plane.getPixelStride()!=4)return;
                    java.nio.ByteBuffer pixels=java.nio.ByteBuffer.allocateDirect(width*height*4);
                    java.nio.ByteBuffer src=plane.getBuffer();
                    byte[] row=new byte[width*4];
                    for(int y=0;y<height;y++){
                        src.position(y*plane.getRowStride());
                        if(src.remaining()<row.length)return;
                        src.get(row);pixels.put(row);
                    }
                    pixels.flip();
                    Bitmap cropped=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
                    cropped.copyPixelsFromBuffer(pixels);
                    runOnUiThread(()->{
                        if(generation!=token||isDestroyed()){cropped.recycle();return;}
                        Bitmap old=shown;shown=cropped;preview.setImageBitmap(cropped);if(old!=null)old.recycle();
                    });
                }catch(RuntimeException ignored){}
            },handler);
            DisplayManager dm=getSystemService(DisplayManager.class);
            display=dm.createVirtualDisplay("Sky0458 ThirdParty Presentation Fixture",width,height,dpi,
                    reader.getSurface(),DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC
                            |DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION
                            |DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
            if(display==null||display.getDisplay()==null){release();status.setText("DENIED: no public virtual display.");return;}
            status.setText("Display #"+display.getDisplay().getDisplayId()+" created. Open ExtBridge 外屏选择 and choose this display. Preview is actual virtual-display surface, not a mock. If invisible or rejected, mark DENIED.");
        }catch(RuntimeException rejected){release();status.setText("DENIED: "+rejected.getClass().getSimpleName());}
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
