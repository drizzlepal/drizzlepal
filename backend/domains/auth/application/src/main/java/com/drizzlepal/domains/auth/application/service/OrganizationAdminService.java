package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreateOrganizationCommand;
import com.drizzlepal.domains.auth.application.dto.OrganizationResult;
import com.drizzlepal.domains.auth.application.dto.OrganizationTreeNode;
import com.drizzlepal.domains.auth.application.dto.UpdateOrganizationCommand;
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
