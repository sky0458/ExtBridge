package com.extbridge.helper.sky0458.model;
public final class LauncherApp<I>{
    public final String label,pkg,cls,pinyin,searchBlob;
    public final I icon;
    public LauncherApp(String label,String pkg,String cls,String pinyin,String blob,I icon){
        this.label=label;this.pkg=pkg;this.cls=cls;this.pinyin=pinyin;searchBlob=blob;this.icon=icon;
    }
}
