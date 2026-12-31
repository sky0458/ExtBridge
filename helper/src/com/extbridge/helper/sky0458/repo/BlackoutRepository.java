package com.extbridge.helper.sky0458.repo;

import com.extbridge.helper.sky0458.model.LegacyStatusRecord;
import java.util.function.Consumer;
/** UI-thread view lifecycle, serial background daemon command and UI reply. */
public interface BlackoutRepository {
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
