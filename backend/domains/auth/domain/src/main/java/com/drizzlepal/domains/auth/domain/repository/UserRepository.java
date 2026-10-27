package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.User;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;

public interface UserRepository extends DomainRepository {

    User save(User user);

    Optional<User> findById(UserId userId);

    Optional<User> findByUsernameOrId(String identifier);

    boolean existsByUsername(String username);

    void deleteById(UserId userId);

    PageResult<User> findPage(int page, int size, String keyword);

    PageResult<User> findPage(int page, int size, String keyword, String ownerUserId);

    /**
     * 按 ID 批量查询用户（未命中 ID 静默跳过，只返回实际存在的用户）。
     *
     * @param ids 用户 ID 列表
     * @return 用户聚合列表
     */
    List<User> findByIds(List<String> ids);

}
