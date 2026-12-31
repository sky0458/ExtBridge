package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.WidgetCatalogItem;
import com.extbridge.helper.sky0458.model.WidgetAllocation;
import java.util.List;
public interface WidgetCatalogRepository<C,P,I,H>{
    List<WidgetCatalogItem<P,I>> list(C context);
    String label(C context,int widgetId);
    P info(C context,int widgetId);
    H host(C context);
    WidgetAllocation<H> allocate(C context,P info);
    void delete(H host,int id);
}
