package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.auth.application.admin.command.CreateUserCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateUserCommand;
import com.drizzlepal.domains.auth.application.admin.result.UserResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface UserAdminService {

    UserResult create(CreateUserCommand command, String operatorId);

    UserResult update(UpdateUserCommand command, String operatorId);

    UserResult findById(String id, String operatorId);

    PageResult<UserResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

}
