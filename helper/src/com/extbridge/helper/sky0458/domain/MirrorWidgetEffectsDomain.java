package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.MirrorWidgetEffectsRepository;
public final class MirrorWidgetEffectsDomain<C>{
    private final MirrorWidgetEffectsRepository<C> repo;
    public MirrorWidgetEffectsDomain(MirrorWidgetEffectsRepository<C> r){repo=r;}
    public void beforeReplace(C c,int previous,int next){if(previous>0&&previous!=next)repo.delete(c,previous);}
    public void changed(){repo.changed();}
}
