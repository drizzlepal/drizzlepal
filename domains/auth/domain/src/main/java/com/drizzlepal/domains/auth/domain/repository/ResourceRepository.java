package com.drizzlepal.domains.auth.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.Resource;
import com.drizzlepal.domains.auth.domain.model.ResourceId;

public interface ResourceRepository {

    Resource save(Resource resource);

    Optional<Resource> findById(ResourceId resourceId);

}
