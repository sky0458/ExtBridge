package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.AppRuleFact;
import java.util.List;
import java.util.Map;
public interface AppRulesRepository<C,I>{
    Map<String,Integer> modes();
    List<AppRuleFact<I>> query(C context);
}
