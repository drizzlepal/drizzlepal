package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.result.ResourceResult;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.model.Pageable;
import com.drizzlepal.domains.auth.application.query.ResourceQuery;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;

public class ResourceAdminServiceImpl implements ResourceAdminService {

    private final ResourceRepository resourceRepository;

    private final ResourceQuery resourceQuery;

    public ResourceAdminServiceImpl(ResourceRepository resourceRepository, ResourceQuery resourceQuery) {
        this.resourceRepository = resourceRepository;
        this.resourceQuery = resourceQuery;
    }

    @Override
    public ResourceResult create(CreateResourceCommand command) {
        ResourceId id = new ResourceId(command.getId());
        Resource resource = new Resource(id, ResourceType.valueOf(command.getType()), command.getName());
        resourceRepository.save(resource);
        return toResult(resource);
    }

    @Override
    public ResourceResult update(UpdateResourceCommand command) {
        ResourceId id = new ResourceId(command.getId());
        Resource resource = resourceRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("资源不存在"));
        resource = new Resource(id, ResourceType.valueOf(command.getType()), command.getName());
        resourceRepository.save(resource);
        return toResult(resource);
    }

    @Override
    public ResourceResult findById(String id) {
        Resource resource = resourceRepository.findById(new ResourceId(id))
                .orElseThrow(() -> new IllegalArgumentException("资源不存在"));
        return toResult(resource);
    }

    @Override
    public List<ResourceResult> findAll() {
        return resourceRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public DomainApplicationPage<ResourceResult> page(Pageable pageable, String keyword) {
        DomainApplicationPage<Resource> resourcePage = resourceQuery.findPage(pageable.getPage(), pageable.getSize(),
                keyword);
        List<ResourceResult> records = resourcePage.getRecords().stream().map(this::toResult).toList();
        return new DomainApplicationPage<>(records, resourcePage.getTotal(), resourcePage.getPage(),
                resourcePage.getSize());
    }

    @Override
    public void delete(String id) {
        resourceRepository.deleteById(new ResourceId(id));
    }

    private ResourceResult toResult(Resource resource) {
        return new ResourceResult(resource.getId().getValue(), resource.getType().name(), resource.getName());
    }

}
