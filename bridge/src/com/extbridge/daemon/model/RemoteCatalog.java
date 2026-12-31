package com.extbridge.daemon.model;
import com.extbridge.common.model.Screen;
import java.util.*;
public final class RemoteCatalog {
    public final long epoch;
    public final int active;
    public final boolean suspended;
    private final int[] owned;
    public final List<Screen> screens;
    public RemoteCatalog(long epoch,int active,boolean suspended,int[] owned,List<Screen> screens){
        this.epoch=epoch;this.active=active;this.suspended=suspended;this.owned=owned.clone();
        this.screens=Collections.unmodifiableList(new ArrayList<>(screens));
    }
    public int[] owned(){return owned.clone();}
}
