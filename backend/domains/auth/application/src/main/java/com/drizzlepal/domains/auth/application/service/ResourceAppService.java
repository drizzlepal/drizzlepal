package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreateResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateResourceAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface ResourceAppService extends ApplicationService {

    /** 创建资源。 */
    ResourceAppDto create(CreateResourceAppDto command, String operatorId);

    /** 更新资源。 */
    ResourceAppDto update(UpdateResourceAppDto command, String operatorId);

    /** 按ID查询资源。 */
    ResourceAppDto findById(String id, String operatorId);

    /** 查询全部资源。 */
    List<ResourceAppDto> findAll(String operatorId);

    /** 分页查询资源。 */
    PageResult<ResourceAppDto> page(Pageable pageable, String keyword, String operatorId);

    /** 删除资源。 */
    void delete(String id, String operatorId);

}
