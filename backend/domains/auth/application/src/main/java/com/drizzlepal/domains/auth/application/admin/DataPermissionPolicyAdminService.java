package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import com.drizzlepal.domains.auth.application.admin.command.CreateDataPermissionPolicyCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateDataPermissionPolicyCommand;
import com.drizzlepal.domains.auth.application.admin.result.DataPermissionPolicyResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface DataPermissionPolicyAdminService extends ApplicationService {

    DataPermissionPolicyResult create(CreateDataPermissionPolicyCommand command, String operatorId);

    DataPermissionPolicyResult update(UpdateDataPermissionPolicyCommand command, String operatorId);

    DataPermissionPolicyResult findById(String id, String operatorId);

    PageResult<DataPermissionPolicyResult> page(Pageable pageable, String roleId, String resourceId, String operatorId);

    void delete(String id, String operatorId);

}
