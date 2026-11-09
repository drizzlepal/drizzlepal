package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.RoleDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;

public interface RoleRepositoryDomainRepository extends DomainRepository {

    /** 保存角色。 */
    RoleDomainAggregate save(RoleDomainAggregate role);

    /** 按 ID 查找角色。 */
    Optional<RoleDomainAggregate> findById(RoleIdDomainValueObj roleId);

    /** 查找所有角色。 */
    List<RoleDomainAggregate> findAll();

    /** 判断名称是否已存在（排除指定 ID）。 */
    boolean existsByNameAndIdNot(String name, RoleIdDomainValueObj id);

    /** 按 ID 删除角色。 */
    void deleteById(RoleIdDomainValueObj roleId);

    /** 分页查找角色。 */
    PageResult<RoleDomainAggregate> findPage(int page, int size, String keyword);

}
