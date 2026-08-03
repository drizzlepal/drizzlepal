package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.result.RoleResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface RoleAdminService {

    RoleResult create(CreateRoleCommand command);

    RoleResult update(UpdateRoleCommand command);

    RoleResult findById(String id);

    List<RoleResult> findAll();

    PageResult<RoleResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
