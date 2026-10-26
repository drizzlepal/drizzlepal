package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdatePermissionCommand;
import com.drizzlepal.domains.auth.application.admin.result.PermissionResult;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface PermissionAdminService extends ApplicationService {

    PermissionResult create(CreatePermissionCommand command, String operatorId);

    PermissionResult update(UpdatePermissionCommand command, String operatorId);

    PermissionResult findById(String id, String operatorId);

    List<PermissionResult> findAll(String operatorId);

    PageResult<PermissionResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

}
