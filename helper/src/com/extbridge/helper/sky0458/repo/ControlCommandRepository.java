package com.extbridge.helper.sky0458.repo;
public interface ControlCommandRepository<B,C>{
    boolean stopping();
    boolean live(B binder);
    boolean descriptor(B binder) throws Exception;
    void bind(B binder);
    void start(C context);
    void refresh(C context);
    void exit(C context);
    boolean dockEnabled(C context);
    void dock(C context,boolean enabled);
    int toggleInput();
    void rebuild();
    void home();
    int mirrorSide(int mode);
    int mirror(int mode);
    void split(int action,int arg,String pkg,String cls);
    int rotate(int mode);
}
