package com.drizzlepal.domains.auth.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.auth.application.dto.CreateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyImpactAppDto;
import com.drizzlepal.domains.auth.application.dto.DataPermissionPolicyAppDto;
import com.drizzlepal.domains.auth.application.dto.ImportDataPermissionPoliciesAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateDataPermissionPolicyAppDto;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

public interface DataPermissionPolicyAppService extends ApplicationService {

    DataPermissionPolicyAppDto create(CreateDataPermissionPolicyAppDto command, String operatorId);

    DataPermissionPolicyAppDto update(UpdateDataPermissionPolicyAppDto command, String operatorId);

    DataPermissionPolicyAppDto findById(String id, String operatorId);

    PageResult<DataPermissionPolicyAppDto> page(Pageable pageable, String roleId, String resourceId, String operatorId);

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
    List<DataPermissionPolicyAppDto> importPolicies(ImportDataPermissionPoliciesAppDto command, String operatorId);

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
    DataPermissionPolicyImpactAppDto previewImpact(String scopeType, String scopeValue, String operatorId);

}
