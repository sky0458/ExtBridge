package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.DisplayChoices.Snapshot;

public interface DisplayControlRepository {
    Snapshot snapshot();
    boolean selectLegacy(long epoch, int id, long generation);
    boolean suspendLegacy(long epoch);
}
