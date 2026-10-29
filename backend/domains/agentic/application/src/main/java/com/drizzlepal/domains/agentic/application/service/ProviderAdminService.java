package com.drizzlepal.domains.agentic.application.service;

import com.drizzlepal.domains.agentic.application.dto.CreateProviderCommand;
import com.drizzlepal.domains.agentic.application.dto.ProviderResult;
import com.drizzlepal.domains.agentic.application.dto.UpdateProviderCommand;
import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import java.util.List;

/** 提供商管理服务。 */
public interface ProviderAdminService extends ApplicationService {

    ProviderResult create(CreateProviderCommand command, String operatorId);

    ProviderResult update(UpdateProviderCommand command, String operatorId);

    ProviderResult findById(String id, String operatorId);

    List<ProviderResult> findAll(String operatorId);

    PageResult<ProviderResult> page(Pageable pageable, String keyword, String operatorId);

    void deleteById(String id, String operatorId);
}