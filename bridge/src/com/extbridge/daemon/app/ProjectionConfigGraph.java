package com.extbridge.daemon.app;
import com.extbridge.daemon.repo.ProjectionConfigRepository;
import com.extbridge.daemon.domain.ProjectionConfigDomain;
import com.extbridge.daemon.service.ProjectionConfigService;
public final class ProjectionConfigGraph{
    private ProjectionConfigGraph(){}
    public static ProjectionConfigService create(ProjectionConfigRepository repo){return new ProjectionConfigService(new ProjectionConfigDomain(repo));}
}
