package com.drizzlepal.domains.agentic.application.service;

import com.drizzlepal.domains.agentic.application.dto.CreateProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.ProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.UpdateProviderAppDto;
import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import java.util.List;

/** 提供商管理服务。 */
public interface ProviderAppService extends ApplicationService {

    ProviderAppDto create(CreateProviderAppDto command, String operatorId);

    ProviderAppDto update(UpdateProviderAppDto command, String operatorId);

    ProviderAppDto findById(String id, String operatorId);

    List<ProviderAppDto> findAll(String operatorId);

    PageResult<ProviderAppDto> page(Pageable pageable, String keyword, String operatorId);

    void deleteById(String id, String operatorId);
}