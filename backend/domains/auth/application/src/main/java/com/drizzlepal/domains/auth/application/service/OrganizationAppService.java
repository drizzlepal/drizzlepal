package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreateOrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationNodeAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateOrganizationAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface OrganizationAppService extends ApplicationService {

    OrganizationAppDto create(CreateOrganizationAppDto command, String operatorId);

    OrganizationAppDto update(UpdateOrganizationAppDto command, String operatorId);

    OrganizationAppDto findById(String id, String operatorId);

    List<OrganizationNodeAppDto> findTree(String operatorId);

    PageResult<OrganizationAppDto> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

    OrganizationAppDto activate(String id, String operatorId);

    OrganizationAppDto deactivate(String id, String operatorId);

}
