package com.extbridge.helper.sky0458.repo;
public interface LocalAudioRepository{
    boolean available();int maximum();int volume();boolean muted();void adjust(int direction);void setVolume(int value);void mediaKey(int keyCode);
}
