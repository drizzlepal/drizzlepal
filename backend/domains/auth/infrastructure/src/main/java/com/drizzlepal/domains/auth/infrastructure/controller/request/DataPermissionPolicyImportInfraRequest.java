package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

@Schema(description = "批量导入数据权限策略请求")
public class DataPermissionPolicyImportInfraRequest implements InfrastructureRequest {

    /** 待导入的策略列表。 */
    @Valid
    @NotEmpty(message = "策略列表不能为空")
    @Schema(description = "待导入的策略列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<DataPermissionPolicyCreateInfraRequest> policies;

    /** 获取待导入的策略列表。 */
    public List<DataPermissionPolicyCreateInfraRequest> getPolicies() {
        return policies;
    }

    /** 设置待导入的策略列表。 */
    public void setPolicies(List<DataPermissionPolicyCreateInfraRequest> policies) {
        this.policies = policies;
    }

}
