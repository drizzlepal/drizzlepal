package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.PermissionDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.PermissionIdDomainValueObj;

public interface PermissionRepositoryDomainRepository extends DomainRepository {

    /** 保存权限。 */
    PermissionDomainAggregate save(PermissionDomainAggregate permission);

    /** 按 ID 查找权限。 */
    Optional<PermissionDomainAggregate> findById(PermissionIdDomainValueObj permissionId);

    /** 查找所有权限。 */
    List<PermissionDomainAggregate> findAll();

    /** 判断名称是否已存在（排除指定 ID）。 */
    boolean existsByNameAndIdNot(String name, PermissionIdDomainValueObj id);

    /** 按 ID 删除权限。 */
    void deleteById(PermissionIdDomainValueObj permissionId);

    /** 分页查找权限。 */
    PageResult<PermissionDomainAggregate> findPage(int page, int size, String keyword);

}
