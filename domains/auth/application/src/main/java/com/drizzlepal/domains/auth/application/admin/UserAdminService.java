package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.auth.application.admin.command.CreateUserCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateUserCommand;
import com.drizzlepal.domains.auth.application.admin.result.UserResult;
import com.drizzlepal.commons.structure.DomainApplicationPage;
import com.drizzlepal.commons.structure.Pageable;

public interface UserAdminService {

    UserResult create(CreateUserCommand command);

    UserResult update(UpdateUserCommand command);

    UserResult findById(String id);

    DomainApplicationPage<UserResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
