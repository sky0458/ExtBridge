package com.extbridge.daemon.service;
import com.extbridge.daemon.domain.KeyboardDomain;
public final class KeyboardService{
    private final KeyboardDomain d;
    public KeyboardService(KeyboardDomain d){this.d=d;}
    public void key(int code,int meta){d.key(code,meta);}
    public void ascii(String text){d.ascii(text);}
}
