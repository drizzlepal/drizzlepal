package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;

public interface RoleQuery {

    PageResult<Role> findPage(int page, int size, String keyword);

}
