package com.drizzlepal.domains.auth.infrastructure.controller.admin.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

@Schema(description = "批量导入数据权限策略请求")
public class DataPermissionPolicyImportRequest {

    @Valid
    @NotEmpty(message = "策略列表不能为空")
    @Schema(description = "待导入的策略列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<DataPermissionPolicyCreateRequest> policies;

    public List<DataPermissionPolicyCreateRequest> getPolicies() {
        return policies;
    }

    public void setPolicies(List<DataPermissionPolicyCreateRequest> policies) {
        this.policies = policies;
    }

}
