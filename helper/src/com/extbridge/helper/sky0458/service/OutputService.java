package com.extbridge.helper.sky0458.service;

import com.extbridge.common.domain.DisplayCatalog;
import com.extbridge.common.model.Screen;
import com.extbridge.helper.sky0458.domain.OutputDomain;
import com.extbridge.helper.sky0458.model.DisplayChoices.*;
import java.util.List;

public final class OutputService {
    public static final class State {
        public final List<Choice> choices;
        public final Snapshot remote;
        State(List<Choice> choices, Snapshot remote) {
            this.choices=choices;this.remote=remote;
        }
    }
    private final DisplayCatalog local;
    private final OutputDomain output;
    public OutputService(DisplayCatalog local, OutputDomain output) { this.local=local;this.output=output; }
    public State refresh() {
        List<Screen> screens=local.refresh();
        Snapshot remote=output.remote();
        return new State(output.choices(screens,remote),remote);
    }
    public void removed(int id) {local.removed(id);}
    public boolean selectLegacy(Choice choice) {return output.selectLegacy(choice,output.remote());}
    public boolean prepareBasic(Choice choice) {
        local.refresh();
        return choice.local!=null && local.matches(choice.local.id,choice.local.generation)
                && output.prepareBasic(choice,output.remote());
    }
    public Screen currentScreen(Screen screen,long epoch,State state) {
        if(screen==null||epoch!=state.remote.epoch)return null;
        for(Choice choice:state.choices)
            if(choice.local!=null&&choice.local.id==screen.id&&choice.local.generation==screen.generation
                    &&choice.basicAllowed&&(state.remote.transport==Snapshot.Transport.OFFLINE
                    ||(state.remote.activeLegacy<0&&state.remote.suspended)))return choice.local;
        return null;
    }
    public boolean stillValid(Screen screen,long epoch,State state){return currentScreen(screen,epoch,state)!=null;}
}
