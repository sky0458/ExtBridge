package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.PackagePresentationRepository;
public final class PackagePresentationDomain<P,I>{
    private final PackagePresentationRepository<P,I> repo;
    public PackagePresentationDomain(PackagePresentationRepository<P,I> repo){this.repo=repo;}
    public I cloneDrawable(I d){return repo.cloneDrawable(d);}
    public I getCachedIcon(P p,String pkg){return repo.getCachedIcon(p,pkg);}
    public String getCachedLabel(P p,String pkg){return repo.getCachedLabel(p,pkg);}
    public String resolvePkgLabel(String pkg){return repo.resolvePkgLabel(pkg);}
}
