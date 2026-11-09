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

    /** 创建提供商。 */
    ProviderAppDto create(CreateProviderAppDto command, String operatorId);

    /** 更新提供商。 */
    ProviderAppDto update(UpdateProviderAppDto command, String operatorId);

    /** 按 ID 查找提供商。 */
    ProviderAppDto findById(String id, String operatorId);

    /** 查找提供商列表。 */
    List<ProviderAppDto> findAll(String operatorId);

    /** 分页查询提供商。 */
    PageResult<ProviderAppDto> page(Pageable pageable, String keyword, String operatorId);

    /** 按 ID 删除提供商。 */
    void deleteById(String id, String operatorId);
}