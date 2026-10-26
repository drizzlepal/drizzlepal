package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.common.domain.repository.PageResult;

public interface DataPermissionPolicyQuery extends ApplicationQuery<DataPermissionPolicy> {

    PageResult<DataPermissionPolicy> findPage(int page, int size, String roleId, String resourceId);

}
