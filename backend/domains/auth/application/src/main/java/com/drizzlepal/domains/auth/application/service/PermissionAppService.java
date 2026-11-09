package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreatePermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.PermissionAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdatePermissionAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface PermissionAppService extends ApplicationService {

    /** 创建权限。 */
    PermissionAppDto create(CreatePermissionAppDto command, String operatorId);

    /** 更新权限。 */
    PermissionAppDto update(UpdatePermissionAppDto command, String operatorId);

    /** 按ID查询权限。 */
    PermissionAppDto findById(String id, String operatorId);

    /** 查询全部权限。 */
    List<PermissionAppDto> findAll(String operatorId);

    /** 分页查询权限。 */
    PageResult<PermissionAppDto> page(Pageable pageable, String keyword, String operatorId);

    /** 删除权限。 */
    void delete(String id, String operatorId);

}
