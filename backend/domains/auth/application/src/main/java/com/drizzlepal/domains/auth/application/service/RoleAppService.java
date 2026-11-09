package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreateRoleAppDto;
import com.drizzlepal.domains.auth.application.dto.RoleAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateRoleAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface RoleAppService extends ApplicationService {

    /** 创建角色。 */
    RoleAppDto create(CreateRoleAppDto command, String operatorId);

    /** 更新角色。 */
    RoleAppDto update(UpdateRoleAppDto command, String operatorId);

    /** 按ID查询角色。 */
    RoleAppDto findById(String id, String operatorId);

    /** 查询全部角色。 */
    List<RoleAppDto> findAll(String operatorId);

    /** 分页查询角色。 */
    PageResult<RoleAppDto> page(Pageable pageable, String keyword, String operatorId);

    /** 删除角色。 */
    void delete(String id, String operatorId);

    /** 启用角色。 */
    RoleAppDto activate(String id, String operatorId);

    /** 禁用角色。 */
    RoleAppDto deactivate(String id, String operatorId);

}
