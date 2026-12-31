package com.extbridge.helper.sky0458.repo;
public interface DockControlRepository<C>{
    Boolean liveValue();
    boolean preference(C ctx);
    void write(C ctx,boolean enabled);
    void apply(boolean enabled);
}
