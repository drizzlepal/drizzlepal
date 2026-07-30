package com.drizzlepal.domains.auth.application.query;

import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.domain.model.aggregate.User;

public interface UserQuery {

    DomainApplicationPage<User> findPage(int page, int size, String keyword);

}
