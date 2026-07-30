package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationResult;
import com.drizzlepal.domains.auth.application.admin.result.OrganizationTreeNode;
import com.drizzlepal.domains.auth.application.model.DomainApplicationPage;
import com.drizzlepal.domains.auth.application.model.Pageable;

public interface OrganizationAdminService {

    OrganizationResult create(CreateOrganizationCommand command);

    OrganizationResult update(UpdateOrganizationCommand command);

    OrganizationResult findById(String id);

    List<OrganizationTreeNode> findTree();

    DomainApplicationPage<OrganizationResult> page(Pageable pageable, String keyword);

    void delete(String id);

}
