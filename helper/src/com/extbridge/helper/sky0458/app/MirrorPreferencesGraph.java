package com.extbridge.helper.sky0458.app;
import android.content.Context;
import com.extbridge.helper.sky0458.repo.database.AndroidMirrorPreferences;
import com.extbridge.helper.sky0458.domain.MirrorPreferencesDomain;
import com.extbridge.helper.sky0458.service.MirrorPreferencesService;
public final class MirrorPreferencesGraph {
    private MirrorPreferencesGraph(){}
    public static MirrorPreferencesService create(Context ctx){return new MirrorPreferencesService(new MirrorPreferencesDomain(new AndroidMirrorPreferences(ctx)));}
}
