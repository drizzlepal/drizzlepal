package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;

public interface PermissionQuery extends ApplicationQuery<Permission> {

    PageResult<Permission> findPage(int page, int size, String keyword);

}
