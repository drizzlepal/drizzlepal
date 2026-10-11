package com.drizzlepal.domains.auth.application.admin.command;

import java.util.List;

/**
 * 批量导入数据权限策略命令。
 *
 * @param policies
 *        待导入的策略创建命令列表
 */
public record ImportDataPermissionPoliciesCommand(List<CreateDataPermissionPolicyCommand> policies) {
}