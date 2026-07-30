package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;

public interface OrganizationQuery {

    DomainApplicationPage<Organization> findPage(int page, int size, String keyword);

}
