package com.extbridge.helper.sky0458.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.extbridge.helper.sky0458.R;
import com.extbridge.helper.sky0458.repo.manager.BinderConnectionRepository;
import com.extbridge.helper.sky0458.controller.OutputController;

/** Independent public-API entry: no overlay, accessibility, adb or daemon activation needed. */
public final class PresentationActivity extends Activity {
    private OutputController output;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        LinearLayout screen=new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        int pad=(int)(24*getResources().getDisplayMetrics().density);
        screen.setPadding(pad,pad,pad,pad);
        TextView title=new TextView(this);
        title.setText(R.string.presentation_title);title.setTextSize(24);
        TextView info=new TextView(this);info.setText(R.string.presentation_help);info.setTextSize(16);
        Button select=new Button(this);select.setText(R.string.presentation_select);
        screen.addView(title);screen.addView(info);screen.addView(select);
        setContentView(screen);
        output=OutputGraph.create(this);
        select.setOnClickListener(v->output.openChooser());
    }
    @Override protected void onResume(){super.onResume();BinderConnectionRepository.requestBinder(this);if(output!=null)output.start();}
    @Override protected void onPause(){if(output!=null)output.stop();super.onPause();}
    @Override protected void onDestroy(){if(output!=null)output.close();super.onDestroy();}
}
