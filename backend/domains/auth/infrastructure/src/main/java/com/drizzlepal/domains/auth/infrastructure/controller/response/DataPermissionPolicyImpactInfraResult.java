package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "数据权限策略影响面预览响应")
public class DataPermissionPolicyImpactInfraResult implements InfrastructureResponse {

    /** 策略类型。 */
    @Schema(description = "策略类型")
    private String scopeType;

    /** 作用域值。 */
    @Schema(description = "作用域值")
    private String scopeValue;

    /** 引用该作用域值的策略列表。 */
    @Schema(description = "引用该作用域值的策略列表")
    private List<DataPermissionPolicyInfraResult> policies;

    /**
     * 无参构造。
     */
    public DataPermissionPolicyImpactInfraResult() {}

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
    public DataPermissionPolicyImpactInfraResult(String scopeType, String scopeValue,
            List<DataPermissionPolicyInfraResult> policies) {
        this.scopeType = scopeType;
        this.scopeValue = scopeValue;
        this.policies = policies;
    }

    /** 获取策略类型。 */
    public String getScopeType() {
        return scopeType;
    }

    /** 设置策略类型。 */
    public void setScopeType(String scopeType) {
        this.scopeType = scopeType;
    }

    /** 获取作用域值。 */
    public String getScopeValue() {
        return scopeValue;
    }

    /** 设置作用域值。 */
    public void setScopeValue(String scopeValue) {
        this.scopeValue = scopeValue;
    }

    /** 获取引用该作用域值的策略列表。 */
    public List<DataPermissionPolicyInfraResult> getPolicies() {
        return policies;
    }

    /** 设置引用该作用域值的策略列表。 */
    public void setPolicies(List<DataPermissionPolicyInfraResult> policies) {
        this.policies = policies;
    }

}
