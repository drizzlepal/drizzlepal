package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreatePermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.PermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdatePermissionAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface PermissionAppService extends ApplicationService {

    PermissionAppDto create(CreatePermissionAppDto command, String operatorId);

    PermissionAppDto update(UpdatePermissionAppDto command, String operatorId);

    PermissionAppDto findById(String id, String operatorId);

    List<PermissionAppDto> findAll(String operatorId);

    PageResult<PermissionAppDto> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

}
