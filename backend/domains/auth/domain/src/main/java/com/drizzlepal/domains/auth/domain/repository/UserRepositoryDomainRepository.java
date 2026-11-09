package com.drizzlepal.domains.auth.domain.repository;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.domain.model.aggregate.UserDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;

public interface UserRepositoryDomainRepository extends DomainRepository {

    /** 保存用户。 */
    UserDomainAggregate save(UserDomainAggregate user);

    /** 按 ID 查找用户。 */
    Optional<UserDomainAggregate> findById(UserIdDomainValueObj userId);

    /** 按用户名或 ID 查找用户。 */
    Optional<UserDomainAggregate> findByUsernameOrId(String identifier);

    /** 判断用户名是否存在。 */
    boolean existsByUsername(String username);

    /** 按 ID 删除用户。 */
    void deleteById(UserIdDomainValueObj userId);

    /** 分页查找用户。 */
    PageResult<UserDomainAggregate> findPage(int page, int size, String keyword);

    /** 分页查找用户（带所属用户 ID）。 */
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
