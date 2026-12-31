package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.LocalAudioDomain;
public final class LocalAudioService{
    private final LocalAudioDomain d;
    public LocalAudioService(LocalAudioDomain d){this.d=d;}
    public boolean available(){return d.available();}
    public int maximum(){return d.maximum();}
    public int volume(){return d.volume();}
    public boolean muted(){return d.muted();}
    public void adjust(int v){d.adjust(v);}
    public void setVolume(int v){d.setVolume(v);}
    public void mediaKey(int key){d.mediaKey(key);}
}
