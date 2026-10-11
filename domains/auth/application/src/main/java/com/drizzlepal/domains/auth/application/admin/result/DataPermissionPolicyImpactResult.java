package com.drizzlepal.domains.auth.application.admin.result;

import java.util.List;

/**
 * 数据权限策略影响面预览结果：按 scopeType + scopeValue 反查到的引用策略列表。
 *
 * @param scopeType
 *        策略类型
 * @param scopeValue
 *        作用域值
 * @param policies
 *        引用该作用域值的策略列表
 */
public record DataPermissionPolicyImpactResult(String scopeType, String scopeValue,
        List<DataPermissionPolicyResult> policies) {
}