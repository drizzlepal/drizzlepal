package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.common.application.query.ApplicationQuery;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;

public interface OrganizationQuery extends ApplicationQuery<Organization> {

    PageResult<Organization> findPage(int page, int size, String keyword);

}
