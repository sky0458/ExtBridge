package com.extbridge.helper.sky0458.controller;

import android.app.Presentation;
import android.content.Context;
import android.os.Bundle;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;
import android.graphics.Point;
import android.widget.LinearLayout;
import android.view.View;
import android.graphics.Color;
import com.extbridge.helper.sky0458.R;
import com.extbridge.common.model.Screen;

/** App-owned content only; no injected mouse, mirrored apps or external Activity launching. */
final class ExternalPresentation extends Presentation {
    private TextView information;
    private String rendered="";
    ExternalPresentation(Context context, Display display) { super(context,display); }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if(getWindow()!=null) getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        LinearLayout panel=new LinearLayout(getContext());
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(0xff152638);
        TextView text = new TextView(getContext());
        information=text;
        text.setGravity(Gravity.CENTER);
        text.setTextSize(28);
        text.setTextColor(Color.WHITE);
        text.setBackgroundColor(0xff152638);
        Display display=getDisplay();
        Point logical=new Point();display.getRealSize(logical);
        render(getContext().getString(R.string.presentation_local_label,display.getDisplayId(),display.getName(),logical.x,logical.y,Math.round(display.getRefreshRate())));
        panel.addView(text,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout bars=new LinearLayout(getContext());bars.setOrientation(LinearLayout.HORIZONTAL);
        for(int color:new int[]{0xffc73737,0xffe8b343,0xff3bae83,0xff448bd1,0xffe5e9ef}){
            View stripe=new View(getContext());stripe.setBackgroundColor(color);
            bars.addView(stripe,new LinearLayout.LayoutParams(0,-1,1f));
        }
        panel.addView(bars,new LinearLayout.LayoutParams(-1,(int)(36*getContext().getResources().getDisplayMetrics().density)));
        setContentView(panel);
    }

    /** Main-thread update of the existing window using its observed instance metrics.
     * FPS-only changes update text, never dispose/recreate or change focus.
     */
    void updateMetrics(Screen screen) {
        if(screen.id!=getDisplay().getDisplayId())return;
        String label=getContext().getString(R.string.presentation_local_label,screen.id,screen.name,
                screen.width,screen.height,Math.round(screen.refreshHz))
                +getContext().getString(R.string.presentation_metrics_suffix,screen.densityDpi,screen.rotation*90,screen.state,screen.flags);
        render(label);
    }
    private void render(String label) {
        String next=getContext().getString(R.string.presentation_content)+"\n\n"+label;
        if(information!=null&&!next.equals(rendered)){rendered=next;information.setText(next);}
    }
}
