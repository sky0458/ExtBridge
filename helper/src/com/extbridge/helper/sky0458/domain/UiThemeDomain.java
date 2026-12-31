package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.UiThemePreferences;
public final class UiThemeDomain {
    private final UiThemePreferences repo;
    public UiThemeDomain(UiThemePreferences repo){this.repo=repo;}
    private static int clamp(int x){return Math.max(0,Math.min(2,x));}
    public int get(){return clamp(repo.get());}
    public void set(int value){repo.set(clamp(value));}
}
