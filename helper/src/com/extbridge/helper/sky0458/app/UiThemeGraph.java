package com.extbridge.helper.sky0458.app;
import android.content.Context;
import com.extbridge.helper.sky0458.domain.UiThemeDomain;
import com.extbridge.helper.sky0458.repo.database.AndroidUiThemePreferences;
import com.extbridge.helper.sky0458.service.UiThemeService;
public final class UiThemeGraph {
    private UiThemeGraph(){}
    public static UiThemeService create(Context ctx){return new UiThemeService(new UiThemeDomain(new AndroidUiThemePreferences(ctx)));}
}
