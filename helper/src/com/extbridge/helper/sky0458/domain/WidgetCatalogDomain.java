package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.WidgetCatalogItem;
import com.extbridge.helper.sky0458.model.WidgetAllocation;
import com.extbridge.helper.sky0458.repo.WidgetCatalogRepository;
import java.util.*;
public final class WidgetCatalogDomain<C,P,I,H>{
    private final WidgetCatalogRepository<C,P,I,H> repo;
    public WidgetCatalogDomain(WidgetCatalogRepository<C,P,I,H> repo){this.repo=repo;}
    public List<WidgetCatalogItem<P,I>> list(C c){List<WidgetCatalogItem<P,I>> out=new ArrayList<>(repo.list(c));out.sort(Comparator.comparing(w->w.title.toLowerCase(Locale.ROOT)));return out;}
    public String label(C c,int id){return id<=0?null:repo.label(c,id);}
    public P info(C c,int id){return repo.info(c,id);}
    public H host(C c){return repo.host(c);}
    public WidgetAllocation<H> allocate(C c,P p){return repo.allocate(c,p);}
    public void delete(H h,int id){if(id>0)repo.delete(h,id);}
    public boolean needsConfigure(boolean has,boolean optional){return has&&!optional;}
}
