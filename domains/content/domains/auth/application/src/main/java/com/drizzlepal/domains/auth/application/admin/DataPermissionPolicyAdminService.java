package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import com.drizzlepal.domains.auth.application.admin.command.CreateDataPermissionPolicyCommand;
import com.drizzlepal.domains.auth.application.admin.command.ImportDataPermissionPoliciesCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateDataPermissionPolicyCommand;
import com.drizzlepal.domains.auth.application.admin.result.DataPermissionPolicyImpactResult;
import com.drizzlepal.domains.auth.application.admin.result.DataPermissionPolicyResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

public interface DataPermissionPolicyAdminService extends ApplicationService {

    DataPermissionPolicyResult create(CreateDataPermissionPolicyCommand command, String operatorId);

    DataPermissionPolicyResult update(UpdateDataPermissionPolicyCommand command, String operatorId);

    DataPermissionPolicyResult findById(String id, String operatorId);

    PageResult<DataPermissionPolicyResult> page(Pageable pageable, String roleId, String resourceId, String operatorId);

    void delete(String id, String operatorId);

    /**
     * 批量导入数据权限策略。
     *
     * @param command
     *        批量导入命令
     * @param operatorId
     *        操作人ID
     * @return 导入结果列表
     */
    List<DataPermissionPolicyResult> importPolicies(ImportDataPermissionPoliciesCommand command, String operatorId);

    /**
     * 查询策略影响面：按 scopeType + scopeValue 反查引用该值的策略列表。
     *
     * @param scopeType
     *        策略类型
     * @param scopeValue
     *        作用域值
     * @param operatorId
     *        操作人ID
     * @return 影响面结果
     */
    DataPermissionPolicyImpactResult previewImpact(String scopeType, String scopeValue, String operatorId);

}
