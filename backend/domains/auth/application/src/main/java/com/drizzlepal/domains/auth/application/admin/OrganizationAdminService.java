package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationResult;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationTreeNode;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface OrganizationAdminService extends ApplicationService {

    OrganizationResult create(CreateOrganizationCommand command, String operatorId);

    OrganizationResult update(UpdateOrganizationCommand command, String operatorId);

    OrganizationResult findById(String id, String operatorId);

    List<OrganizationTreeNode> findTree(String operatorId);

    PageResult<OrganizationResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

    OrganizationResult activate(String id, String operatorId);

    OrganizationResult deactivate(String id, String operatorId);

}
