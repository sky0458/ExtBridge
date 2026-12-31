package com.extbridge.helper.sky0458.controller.ui;
import com.extbridge.helper.sky0458.model.LegacyStatusRecord;
import java.util.function.Consumer;
public interface BlackoutViewEffects {
    boolean active();
    boolean viewPresent();
    LegacyStatusRecord status();
    boolean attachView();
    void setActive(boolean active);
    void removeView();
    void updateUi();
    void notifyUnavailable();
    void notifyPermissionRequired();
    void scheduleDim(boolean on,Consumer<Boolean> resultOnUi);
    void requestPoll();
}
