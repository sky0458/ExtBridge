package com.extbridge.helper.sky0458.controller.ui;
import android.view.MotionEvent;
import java.util.concurrent.ExecutorService;
import java.util.function.LongConsumer;
/** Shared physical capture child UI decoder, composed once with the existing input service. */
public interface OverlayCaptureHandle{void reset();boolean current(long token);boolean handle(MotionEvent ev,ExecutorService io,LongConsumer exit);}
