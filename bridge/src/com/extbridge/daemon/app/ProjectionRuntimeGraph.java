package com.extbridge.daemon.app;
import com.extbridge.daemon.domain.ProjectionRuntimeDomain;
import com.extbridge.daemon.repo.ProjectionRuntimeRepository;
import com.extbridge.daemon.service.ProjectionRuntimeService;
public final class ProjectionRuntimeGraph{
    private ProjectionRuntimeGraph(){}
    public static ProjectionRuntimeService create(ProjectionRuntimeRepository r){return new ProjectionRuntimeService(new ProjectionRuntimeDomain(r));}
}
