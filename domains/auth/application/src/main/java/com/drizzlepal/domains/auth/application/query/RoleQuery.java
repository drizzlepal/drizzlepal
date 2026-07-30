package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.domain.model.aggregate.Role;

public interface RoleQuery {

    DomainApplicationPage<Role> findPage(int page, int size, String keyword);

}
