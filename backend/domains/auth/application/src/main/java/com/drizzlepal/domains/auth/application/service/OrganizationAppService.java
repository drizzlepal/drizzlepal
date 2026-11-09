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

    /** 创建组织。 */
    OrganizationAppDto create(CreateOrganizationAppDto command, String operatorId);

    /** 更新组织。 */
    OrganizationAppDto update(UpdateOrganizationAppDto command, String operatorId);

    /** 按ID查询组织。 */
    OrganizationAppDto findById(String id, String operatorId);

    /** 查询组织树。 */
    List<OrganizationNodeAppDto> findTree(String operatorId);

    /** 分页查询组织。 */
    PageResult<OrganizationAppDto> page(Pageable pageable, String keyword, String operatorId);

    /** 删除组织。 */
    void delete(String id, String operatorId);

    /** 启用组织。 */
    OrganizationAppDto activate(String id, String operatorId);

    /** 禁用组织。 */
    OrganizationAppDto deactivate(String id, String operatorId);

}
