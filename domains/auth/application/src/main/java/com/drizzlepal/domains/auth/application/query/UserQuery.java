package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;

public interface UserQuery extends ApplicationQuery<User> {

    PageResult<User> findPage(int page, int size, String keyword);

    PageResult<User> findPage(int page, int size, String keyword, String ownerUserId);

}
