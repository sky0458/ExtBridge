package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.WidgetCatalogDomain;
import com.extbridge.helper.sky0458.model.WidgetCatalogItem;
import com.extbridge.helper.sky0458.model.WidgetAllocation;
import java.util.List;
public final class WidgetCatalogService<C,P,I,H>{
    private final WidgetCatalogDomain<C,P,I,H> d;
    public WidgetCatalogService(WidgetCatalogDomain<C,P,I,H> d){this.d=d;}
    public List<WidgetCatalogItem<P,I>> list(C c){return d.list(c);}
    public String label(C c,int id){return d.label(c,id);}
    public P info(C c,int id){return d.info(c,id);}
    public H host(C c){return d.host(c);}
    public WidgetAllocation<H> allocate(C c,P p){return d.allocate(c,p);}
    public void delete(H h,int id){d.delete(h,id);}
    public boolean needsConfigure(boolean has,boolean optional){return d.needsConfigure(has,optional);}
    public WidgetPendingService pending(){return new WidgetPendingService();}
}
