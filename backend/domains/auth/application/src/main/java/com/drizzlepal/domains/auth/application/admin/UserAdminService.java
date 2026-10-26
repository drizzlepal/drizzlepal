package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import com.drizzlepal.domains.auth.application.admin.command.CreateUserCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateUserCommand;
import com.drizzlepal.domains.auth.application.admin.result.UserResult;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface UserAdminService extends ApplicationService {

    UserResult create(CreateUserCommand command, String operatorId);

    UserResult update(UpdateUserCommand command, String operatorId);

    UserResult findById(String id, String operatorId);

    PageResult<UserResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

    UserResult activate(String id, String operatorId);

    UserResult deactivate(String id, String operatorId);

    UserResult lock(String id, String operatorId);

    UserResult unlock(String id, String operatorId);

}
