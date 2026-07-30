package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.result.PermissionResult;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.model.Pageable;

public interface PermissionAdminService {

    PermissionResult create(CreatePermissionCommand command);

    PermissionResult update(UpdatePermissionCommand command);

    PermissionResult findById(String id);

    List<PermissionResult> findAll();

    DomainApplicationPage<PermissionResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
