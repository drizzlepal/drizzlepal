package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.domain.model.aggregate.Permission;

public interface PermissionQuery {

    DomainApplicationPage<Permission> findPage(int page, int size, String keyword);

}
