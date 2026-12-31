package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.LocalAudioRepository;
public final class LocalAudioDomain{
    private final LocalAudioRepository repo;
    public LocalAudioDomain(LocalAudioRepository r){repo=r;}
    public boolean available(){return repo.available();}
    public int maximum(){return Math.max(1,repo.maximum());}
    public int volume(){return repo.volume();}
    public boolean muted(){return repo.muted();}
    public void adjust(int d){repo.adjust(d);}
    public void setVolume(int v){repo.setVolume(v);}
    public void mediaKey(int key){repo.mediaKey(key);}
}
