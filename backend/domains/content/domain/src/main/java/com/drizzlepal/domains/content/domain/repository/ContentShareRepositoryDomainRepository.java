package com.drizzlepal.domains.content.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentShareDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ContentShareRepositoryDomainRepository extends DomainRepository {

    /** 保存内容分享。 */
    ContentShareDomainValueObj save(ContentShareDomainValueObj share);

    /** 按分享令牌查找内容分享。 */
    Optional<ContentShareDomainValueObj> findByToken(String token);

}
