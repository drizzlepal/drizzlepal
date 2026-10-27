package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;

public interface ResourceRepository extends DomainRepository {

    Resource save(Resource resource);

    Optional<Resource> findById(ResourceId resourceId);

    List<Resource> findAll();

    void deleteById(ResourceId resourceId);

    PageResult<Resource> findPage(int page, int size, String keyword);

}
