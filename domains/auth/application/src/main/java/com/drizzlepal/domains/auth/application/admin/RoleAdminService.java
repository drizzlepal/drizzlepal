package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateRoleCommand;
import com.drizzlepal.domains.auth.application.admin.result.RoleResult;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.model.Pageable;

public interface RoleAdminService {

    RoleResult create(CreateRoleCommand command);

    RoleResult update(UpdateRoleCommand command);

    RoleResult findById(String id);

    List<RoleResult> findAll();

    DomainApplicationPage<RoleResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
