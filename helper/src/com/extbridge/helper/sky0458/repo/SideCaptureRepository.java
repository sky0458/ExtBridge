package com.extbridge.helper.sky0458.repo;
public interface SideCaptureRepository<C>{
    void launch(C context);
    void releaseDaemonCapture();
}
