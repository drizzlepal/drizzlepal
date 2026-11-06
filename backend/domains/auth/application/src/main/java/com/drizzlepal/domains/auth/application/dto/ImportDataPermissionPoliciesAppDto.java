package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 批量导入数据权限策略命令。
 */
@AllArgsConstructor
@Data
public class ImportDataPermissionPoliciesAppDto implements ApplicationDto {

    /** 待导入的数据权限策略列表。 */
    List<CreateDataPermissionPolicyAppDto> policies;

}
