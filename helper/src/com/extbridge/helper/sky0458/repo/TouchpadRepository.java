package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.LegacyStatusRecord;
public interface TouchpadRepository<C>{
    interface Backend<C>{
        int theme(C context);
        void start(C context);
        void refresh(C context);
        boolean binderConnected();
        void requestBinder(C context);
        void onBinder(Runnable callback);
        void removeBinder(Runnable callback);
        LegacyStatusRecord status();
        int[] mouse(int type,float a,float b);
        void key(int code,int meta);
        void ascii(String text);
        void paste(boolean ctrlV);
        int toggleInput();
        void back();
        void home();
        void moveCursor(float x,float y,boolean pressing);
        int rightClick(int x,int y);
        boolean blackoutActive();
        void toggleBlackout(C context);
    }
    Backend<C> backend();
    void copyText(C context,String text);
}
