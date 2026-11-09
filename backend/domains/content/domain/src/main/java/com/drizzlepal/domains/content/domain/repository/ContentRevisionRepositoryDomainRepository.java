package com.drizzlepal.domains.content.domain.repository;

import java.util.List;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevisionDomainValueObj;
import com.drizzlepal.domains.common.domain.repository.DomainRepository;

public interface ContentRevisionRepositoryDomainRepository extends DomainRepository {

    /** 获取下一个修订版本号。 */
    int nextRevNo(String contentId);

    /** 追加修订版本。 */
    void append(ContentRevisionDomainValueObj revision);

    /** 按内容 ID 查找修订版本列表。 */
    List<ContentRevisionDomainValueObj> findByContentId(String contentId);

    /** 按内容 ID 和修订版本号查找修订版本。 */
    ContentRevisionDomainValueObj findByIdAndRevNo(String contentId, int revNo);

}
