package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.AppRuleFact;
import com.extbridge.helper.sky0458.repo.AppRulesRepository;
import java.util.*;
public final class AppRulesDomain<C,I>{
    private final AppRulesRepository<C,I> repo;
    public AppRulesDomain(AppRulesRepository<C,I> repo){this.repo=repo;}
    public List<AppRuleFact<I>> list(C c){
        Map<String,Integer> modes=repo.modes();Map<String,AppRuleFact<I>> unique=new LinkedHashMap<>();
        for(AppRuleFact<I> a:repo.query(c)){
            if(!unique.containsKey(a.pkg))unique.put(a.pkg,new AppRuleFact<>(a.pkg,a.label,a.icon,modes.getOrDefault(a.pkg,0)));
        }
        List<AppRuleFact<I>> sorted=new ArrayList<>(unique.values());
        sorted.sort(Comparator.<AppRuleFact<I>>comparingInt(a->a.mode>0?0:1).thenComparing(a->a.label,String.CASE_INSENSITIVE_ORDER));
        return sorted;
    }
}
