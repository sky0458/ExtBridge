package com.extbridge.helper.sky0458.repo;
public interface PackagePresentationRepository<P,I>{
    I cloneDrawable(I d);
    I getCachedIcon(P manager,String pkg);
    String getCachedLabel(P manager,String pkg);
    String resolvePkgLabel(String pkg);
}
