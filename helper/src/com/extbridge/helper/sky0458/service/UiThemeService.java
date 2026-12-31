package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.UiThemeDomain;
public final class UiThemeService {
    private final UiThemeDomain domain;
    public UiThemeService(UiThemeDomain domain){this.domain=domain;}
    public int get(){return domain.get();}
    public void set(int value){domain.set(value);}
}
