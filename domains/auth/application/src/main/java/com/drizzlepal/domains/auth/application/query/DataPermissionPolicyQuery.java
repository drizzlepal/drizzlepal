package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.auth.domain.model.aggregate.DataPermissionPolicy;
import com.drizzlepal.domains.common.domain.structure.PageResult;

public interface DataPermissionPolicyQuery {

    PageResult<DataPermissionPolicy> findPage(int page, int size, String roleId, String resourceId);

}
