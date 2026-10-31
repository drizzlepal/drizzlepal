package com.drizzlepal.domains.auth.application.dto;

import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 批量导入数据权限策略命令。
 *
 * @param policies
 *        待导入的策略创建命令列表
 */
public record ImportDataPermissionPoliciesAppDto(
        List<CreateDataPermissionPolicyAppDto> policies) implements ApplicationDto {}