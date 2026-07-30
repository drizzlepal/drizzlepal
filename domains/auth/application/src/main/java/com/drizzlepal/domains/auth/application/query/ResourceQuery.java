package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;

public interface ResourceQuery {

    DomainApplicationPage<Resource> findPage(int page, int size, String keyword);

}
