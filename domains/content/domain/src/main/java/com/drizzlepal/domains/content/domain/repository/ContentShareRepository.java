package com.drizzlepal.domains.content.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentShare;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ContentShareRepository extends DomainRepository {

    ContentShare save(ContentShare share);

    Optional<ContentShare> findByToken(String token);

}
