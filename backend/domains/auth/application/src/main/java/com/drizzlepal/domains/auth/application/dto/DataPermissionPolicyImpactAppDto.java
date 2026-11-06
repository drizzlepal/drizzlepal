package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 数据权限策略影响面预览结果：按 scopeType + scopeValue 反查到的引用策略列表。
 */
@Data
@AllArgsConstructor
public class DataPermissionPolicyImpactAppDto implements ApplicationDto {

    /** 授权范围类型。 */
    String scopeType;

    /** 授权范围值。 */
    String scopeValue;

    /** 命中的数据权限策略列表。 */
    List<DataPermissionPolicyAppDto> policies;

}
