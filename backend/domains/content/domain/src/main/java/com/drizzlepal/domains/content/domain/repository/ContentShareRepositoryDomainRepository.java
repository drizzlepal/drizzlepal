package com.drizzlepal.domains.content.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentShareDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ContentShareRepositoryDomainRepository extends DomainRepository {

    ContentShareDomainValueObj save(ContentShareDomainValueObj share);

    Optional<ContentShareDomainValueObj> findByToken(String token);

}
