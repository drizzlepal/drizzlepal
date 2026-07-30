package com.drizzlepal.domains.auth.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;

public interface ResourceRepository {

    Resource save(Resource resource);

    Optional<Resource> findById(ResourceId resourceId);

    List<Resource> findAll();

    void deleteById(ResourceId resourceId);

}
