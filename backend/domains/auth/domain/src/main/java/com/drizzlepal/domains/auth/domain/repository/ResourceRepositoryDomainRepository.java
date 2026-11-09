package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;

public interface ResourceRepositoryDomainRepository extends DomainRepository {

    /** 保存资源。 */
    ResourceDomainAggregate save(ResourceDomainAggregate resource);

    /** 按 ID 查找资源。 */
    Optional<ResourceDomainAggregate> findById(ResourceIdDomainValueObj resourceId);

    /** 查找所有资源。 */
    List<ResourceDomainAggregate> findAll();

    /** 按 ID 删除资源。 */
    void deleteById(ResourceIdDomainValueObj resourceId);

    /** 分页查找资源。 */
    PageResult<ResourceDomainAggregate> findPage(int page, int size, String keyword);

}
