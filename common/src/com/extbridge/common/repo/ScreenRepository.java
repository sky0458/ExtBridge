package com.extbridge.common.repo;

import com.extbridge.common.model.Screen;
import java.util.List;

/** Snapshot only. Events invalidate an ID via controller before the next read. */
public interface ScreenRepository {
    List<Screen> snapshot();
}
