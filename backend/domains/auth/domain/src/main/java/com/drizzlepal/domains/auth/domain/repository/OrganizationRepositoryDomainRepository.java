package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.OrganizationDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;

public interface OrganizationRepositoryDomainRepository extends DomainRepository {

    /** 保存组织。 */
    OrganizationDomainAggregate save(OrganizationDomainAggregate organization);

    /** 按 ID 查找组织。 */
    Optional<OrganizationDomainAggregate> findById(OrganizationIdDomainValueObj organizationId);

    /** 查找所有组织。 */
    List<OrganizationDomainAggregate> findAll();

    /** 按父组织 ID 查找子组织列表。 */
    List<OrganizationDomainAggregate> findByParentId(OrganizationIdDomainValueObj parentId);

    /** 判断组织 ID 是否存在。 */
    boolean existsById(OrganizationIdDomainValueObj organizationId);

    /** 判断名称是否已存在（排除指定 ID）。 */
    boolean existsByNameAndIdNot(String name, OrganizationIdDomainValueObj id);

    /** 按 ID 删除组织。 */
    void deleteById(OrganizationIdDomainValueObj organizationId);

    /** 分页查找组织。 */
    PageResult<OrganizationDomainAggregate> findPage(int page, int size, String keyword);

}
