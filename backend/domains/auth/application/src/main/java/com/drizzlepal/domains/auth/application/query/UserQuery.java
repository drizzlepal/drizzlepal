package com.drizzlepal.domains.auth.application.query;

import java.util.List;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;

public interface UserQuery extends ApplicationQuery<User> {

    PageResult<User> findPage(int page, int size, String keyword);

    PageResult<User> findPage(int page, int size, String keyword, String ownerUserId);

    /**
     * 按 ID 批量查询用户（未命中 ID 静默跳过，只返回实际存在的用户）。
     *
     * @param ids
     *        用户 ID 列表
     * @return 用户聚合列表
     */
    List<User> findByIds(List<String> ids);

}
