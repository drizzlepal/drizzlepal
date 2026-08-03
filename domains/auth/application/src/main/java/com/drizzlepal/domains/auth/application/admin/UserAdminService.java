package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.auth.application.admin.command.CreateUserCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateUserCommand;
import com.drizzlepal.domains.auth.application.admin.result.UserResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface UserAdminService {

    UserResult create(CreateUserCommand command);

    UserResult update(UpdateUserCommand command);

    UserResult findById(String id);

    PageResult<UserResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
