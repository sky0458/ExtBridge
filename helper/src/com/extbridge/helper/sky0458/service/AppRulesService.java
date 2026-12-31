package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.AppRulesDomain;
import com.extbridge.helper.sky0458.model.AppRuleFact;
import java.util.List;
public final class AppRulesService<C,I>{
    private final AppRulesDomain<C,I> d;
    public AppRulesService(AppRulesDomain<C,I> d){this.d=d;}
    public List<AppRuleFact<I>> list(C ctx){return d.list(ctx);}
}
