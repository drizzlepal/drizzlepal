package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationResult;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationTreeNode;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface OrganizationAdminService {

    OrganizationResult create(CreateOrganizationCommand command);

    OrganizationResult update(UpdateOrganizationCommand command);

    OrganizationResult findById(String id);

    List<OrganizationTreeNode> findTree();

    PageResult<OrganizationResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
