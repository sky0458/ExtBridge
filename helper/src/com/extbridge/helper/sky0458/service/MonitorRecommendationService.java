package com.extbridge.helper.sky0458.service;
import com.extbridge.helper.sky0458.domain.MonitorRecommendationDomain;
import com.extbridge.helper.sky0458.model.MonitorRecommendation;
public final class MonitorRecommendationService{
    private final MonitorRecommendationDomain domain=new MonitorRecommendationDomain();
    public MonitorRecommendation recommend(String raw,int w,int h,float fps){return domain.recommend(raw,w,h,fps);}
}
