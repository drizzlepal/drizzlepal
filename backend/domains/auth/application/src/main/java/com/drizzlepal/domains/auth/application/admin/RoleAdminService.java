package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.result.RoleResult;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface RoleAdminService extends ApplicationService {

    RoleResult create(CreateRoleCommand command, String operatorId);

    RoleResult update(UpdateRoleCommand command, String operatorId);

    RoleResult findById(String id, String operatorId);

    List<RoleResult> findAll(String operatorId);

    PageResult<RoleResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

    RoleResult activate(String id, String operatorId);

    RoleResult deactivate(String id, String operatorId);

}
