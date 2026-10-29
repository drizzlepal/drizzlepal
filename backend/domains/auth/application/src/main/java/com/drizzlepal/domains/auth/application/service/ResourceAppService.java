package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreateResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateResourceAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface ResourceAppService extends ApplicationService {

    ResourceAppDto create(CreateResourceAppDto command, String operatorId);

    ResourceAppDto update(UpdateResourceAppDto command, String operatorId);

    ResourceAppDto findById(String id, String operatorId);

    List<ResourceAppDto> findAll(String operatorId);

    PageResult<ResourceAppDto> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

}
