package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import android.media.AudioManager;
import android.view.KeyEvent;
import com.extbridge.helper.sky0458.repo.LocalAudioRepository;
public final class AndroidLocalAudioRepository implements LocalAudioRepository{
    private final AudioManager audio;
    public AndroidLocalAudioRepository(Context c){audio=(AudioManager)c.getSystemService(Context.AUDIO_SERVICE);}
    public boolean available(){return audio!=null;}
    public int maximum(){return audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);}
    public int volume(){return audio.getStreamVolume(AudioManager.STREAM_MUSIC);}
    public boolean muted(){return audio.isStreamMute(AudioManager.STREAM_MUSIC);}
    public void adjust(int d){audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,d,0);}
    public void setVolume(int v){audio.setStreamVolume(AudioManager.STREAM_MUSIC,v,0);}
    public void mediaKey(int key){audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));}
}
