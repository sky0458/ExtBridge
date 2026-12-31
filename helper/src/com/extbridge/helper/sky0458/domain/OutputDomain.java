package com.extbridge.helper.sky0458.domain;

import com.extbridge.common.model.Screen;
import com.extbridge.helper.sky0458.repo.DisplayControlRepository;
import com.extbridge.helper.sky0458.model.DisplayChoices.*;
import java.util.*;

public final class OutputDomain {
    private final DisplayControlRepository control;
    public OutputDomain(DisplayControlRepository control) { this.control=control; }

    public Snapshot remote() { return control.snapshot(); }

    public List<Choice> choices(List<Screen> local, Snapshot remote) {
        List<Choice> out = new ArrayList<>();
        Map<Integer,RemoteDisplay> byId = new HashMap<>();
        for (RemoteDisplay item : remote.displays) byId.put(item.id,item);
        for (Screen screen : local) {
            if (!screen.candidate() || remote.owned.contains(screen.id)) continue;
            RemoteDisplay info=byId.remove(screen.id);
            // With a connected but incompatible daemon, output ownership cannot be proven.
            boolean basic=screen.presentation && screen.outputAvailable() && remote.transport!=Snapshot.Transport.UNSUPPORTED;
            out.add(new Choice(screen,info,remote.epoch,basic));
        }
        for (RemoteDisplay item:byId.values()) {
            if (!remote.owned.contains(item.id) && item.legacy) out.add(new Choice(null,item,remote.epoch,false));
        }
        return out;
    }

    public boolean selectLegacy(Choice choice, Snapshot now) {
        if (!choice.legacyAllowed() || now.transport!=Snapshot.Transport.READY
                || choice.epoch!=now.epoch) return false;
        for (RemoteDisplay item:now.displays)
            if (item.id==choice.remote.id && item.generation==choice.remote.generation && item.legacy)
                return control.selectLegacy(now.epoch,item.id,item.generation);
        return false;
    }

    public boolean prepareBasic(Choice choice, Snapshot now) {
        if (!choice.basicAllowed || choice.local==null || now.owned.contains(choice.local.id)) return false;
        if (now.transport==Snapshot.Transport.OFFLINE) return choice.epoch==0;
        return now.transport==Snapshot.Transport.READY && choice.epoch==now.epoch
                && control.suspendLegacy(now.epoch);
    }
}
