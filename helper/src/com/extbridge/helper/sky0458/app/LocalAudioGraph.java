package com.extbridge.helper.sky0458.app;
import android.content.Context;
import com.extbridge.helper.sky0458.service.LocalAudioService;
import com.extbridge.helper.sky0458.domain.LocalAudioDomain;
import com.extbridge.helper.sky0458.repo.manager.AndroidLocalAudioRepository;
public final class LocalAudioGraph{
    private LocalAudioGraph(){}
    public static LocalAudioService create(Context c){return new LocalAudioService(new LocalAudioDomain(new AndroidLocalAudioRepository(c)));}
}
