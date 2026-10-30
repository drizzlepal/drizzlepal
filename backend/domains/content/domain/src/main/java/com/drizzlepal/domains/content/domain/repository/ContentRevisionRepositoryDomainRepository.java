package com.drizzlepal.domains.content.domain.repository;

import java.util.List;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevisionDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ContentRevisionRepositoryDomainRepository extends DomainRepository {

    int nextRevNo(String contentId);

    void append(ContentRevisionDomainValueObj revision);

    List<ContentRevisionDomainValueObj> findByContentId(String contentId);

    ContentRevisionDomainValueObj findByIdAndRevNo(String contentId, int revNo);

}
