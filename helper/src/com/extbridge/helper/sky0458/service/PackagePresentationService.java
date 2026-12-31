package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.PackagePresentationDomain;
public final class PackagePresentationService<P,I>{
    private final PackagePresentationDomain<P,I> d;
    public PackagePresentationService(PackagePresentationDomain<P,I> d){this.d=d;}
    public I cloneDrawable(I i){return d.cloneDrawable(i);}
    public I getCachedIcon(P p,String pkg){return d.getCachedIcon(p,pkg);}
    public String getCachedLabel(P p,String pkg){return d.getCachedLabel(p,pkg);}
    public String resolvePkgLabel(String pkg){return d.resolvePkgLabel(pkg);}
}
