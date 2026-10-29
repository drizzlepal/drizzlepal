package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreateRoleAppDto;
import com.drizzlepal.domains.auth.application.dto.RoleAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateRoleAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface RoleAppService extends ApplicationService {

    RoleAppDto create(CreateRoleAppDto command, String operatorId);

    RoleAppDto update(UpdateRoleAppDto command, String operatorId);

    RoleAppDto findById(String id, String operatorId);

    List<RoleAppDto> findAll(String operatorId);

    PageResult<RoleAppDto> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

    RoleAppDto activate(String id, String operatorId);

    RoleAppDto deactivate(String id, String operatorId);

}
