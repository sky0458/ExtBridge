package com.extbridge.helper.sky0458.controller;

import android.app.Presentation;
import android.content.Context;
import android.os.Bundle;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;
import android.graphics.Color;

/** App-owned content only; no injected mouse, mirrored apps or external Activity launching. */
final class ExternalPresentation extends Presentation {
    ExternalPresentation(Context context, Display display) { super(context,display); }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if(getWindow()!=null) getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        TextView text = new TextView(getContext());
        text.setGravity(Gravity.CENTER);
        text.setTextSize(28);
        text.setTextColor(Color.WHITE);
        text.setBackgroundColor(0xff152638);
        text.setText("ExtBridge / Sky0458\nPresentation 基础输出\n仅显示本应用内容 · 非扩展桌面或镜像");
        setContentView(text);
    }
}
