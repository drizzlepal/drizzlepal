package com.drizzlepal.domains.auth.infrastructure.controller.admin.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "数据权限策略影响面预览响应")
public class DataPermissionPolicyImpactResponse {

    @Schema(description = "策略类型")
    private String scopeType;

    @Schema(description = "作用域值")
    private String scopeValue;

    @Schema(description = "引用该作用域值的策略列表")
    private List<DataPermissionPolicyResponse> policies;

    /**
     * 无参构造。
     */
    public DataPermissionPolicyImpactResponse() {
    }

    /**
     * 构造数据权限策略影响响应。
     *
     * @param scopeType
     *        作用域类型
     * @param scopeValue
     *        作用域值
     * @param policies
     *        命中的数据权限策略列表
     */
    public DataPermissionPolicyImpactResponse(String scopeType, String scopeValue,
            List<DataPermissionPolicyResponse> policies) {
        this.scopeType = scopeType;
        this.scopeValue = scopeValue;
        this.policies = policies;
    }

    public String getScopeType() {
        return scopeType;
    }

    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    public String getScopeValue() {
        return scopeValue;
    }

    public void setScopeValue(String scopeValue) {
        this.scopeValue = scopeValue;
    }

    public List<DataPermissionPolicyResponse> getPolicies() {
        return policies;
    }

    public void setPolicies(List<DataPermissionPolicyResponse> policies) {
        this.policies = policies;
    }

}
