package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;

public interface UserRepositoryDomainRepository extends DomainRepository {

    UserDomainAggregate save(UserDomainAggregate user);

    Optional<UserDomainAggregate> findById(UserIdDomainValueObj userId);

    Optional<UserDomainAggregate> findByUsernameOrId(String identifier);

    boolean existsByUsername(String username);

    void deleteById(UserIdDomainValueObj userId);

    PageResult<UserDomainAggregate> findPage(int page, int size, String keyword);

    PageResult<UserDomainAggregate> findPage(int page, int size, String keyword, String ownerUserId);

    /**
     * 按 ID 批量查询用户（未命中 ID 静默跳过，只返回实际存在的用户）。
     *
     * @param ids
     *        用户 ID 列表
     * @return 用户聚合列表
     */
    List<UserDomainAggregate> findByIds(List<String> ids);

}
