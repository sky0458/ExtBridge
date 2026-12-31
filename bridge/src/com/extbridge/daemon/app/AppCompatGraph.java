package com.extbridge.daemon.app;
import com.extbridge.daemon.repo.AppCompatRepository;
import com.extbridge.daemon.domain.AppCompatDomain;
import com.extbridge.daemon.service.AppCompatService;
public final class AppCompatGraph{
    private AppCompatGraph(){}
    public static AppCompatService create(AppCompatRepository repo){return new AppCompatService(new AppCompatDomain(repo));}
}
