package com.extbridge.helper.sky0458.controller.ui;
/** Child UI window lifecycle composed in app; no business/permission API. */
public interface OutputChooserHandle extends AutoCloseable{
    void start();void stop();void openChooser();void close();
}
