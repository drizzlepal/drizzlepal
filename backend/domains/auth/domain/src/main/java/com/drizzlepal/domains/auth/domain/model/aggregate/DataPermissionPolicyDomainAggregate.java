package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.DataScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataPermissionPolicyIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.auth.domain.exception.InvalidDataScopeExceptionDomainException;

public class DataPermissionPolicyDomainAggregate extends AbstractAuditableAggregate {

    /** 策略 ID。 */
    private final DataPermissionPolicyIdDomainValueObj id;

    /** 角色 ID。 */
    private final RoleIdDomainValueObj roleId;

    /** 资源 ID。 */
    private final ResourceIdDomainValueObj resourceId;

    /** 数据范围类型。 */
    private DataScopeTypeDomainEnum scopeType;

    /** 作用域值列表（白/黑名单对应的 ID 集合）。 */
    private List<String> scopeValues;

    /**
     * 构造数据权限策略（无作用域值）。
     *
     * @param id
     *        策略ID
     * @param roleId
     *        角色ID
     * @param resourceId
     *        资源ID
     * @param scopeType
     *        数据范围类型
     */
    public DataPermissionPolicyDomainAggregate(DataPermissionPolicyIdDomainValueObj id, RoleIdDomainValueObj roleId,
            ResourceIdDomainValueObj resourceId, DataScopeTypeDomainEnum scopeType) {
        if (id == null) {
            throw new IllegalArgumentException("策略 ID 不能为空");
        }
        if (roleId == null) {
            throw new IllegalArgumentException("角色 ID 不能为空");
        }
        if (resourceId == null) {
            throw new IllegalArgumentException("资源 ID 不能为空");
        }
        if (scopeType == null) {
            throw new IllegalArgumentException("数据范围类型不能为空");
        }
        // 4 参数构造为“无作用域值”的便捷构造，scopeValues 由分表持久化，于 toDomain 后由 updateScope 补齐并校验，
        // 故此处不做 requiresScopeValues 校验（避免持久化还原时误抛）。
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = List.of();
    }

    /**
     * 构造数据权限策略。
     *
     * @param id
     *        策略ID
     * @param roleId
     *        角色ID
     * @param resourceId
     *        资源ID
     * @param scopeType
     *        数据范围类型
     * @param scopeValues
     *        作用域值列表（白/黑名单对应的ID集合）
     */
    public DataPermissionPolicyDomainAggregate(DataPermissionPolicyIdDomainValueObj id, RoleIdDomainValueObj roleId,
            ResourceIdDomainValueObj resourceId, DataScopeTypeDomainEnum scopeType, List<String> scopeValues) {
        if (id == null) {
            throw new IllegalArgumentException("策略 ID 不能为空");
        }
        if (roleId == null) {
            throw new IllegalArgumentException("角色 ID 不能为空");
        }
        if (resourceId == null) {
            throw new IllegalArgumentException("资源 ID 不能为空");
        }
        if (scopeType == null) {
            throw new IllegalArgumentException("数据范围类型不能为空");
        }
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = normalizeScopeValues(scopeType, scopeValues);
    }

    /** 获取策略 ID。 */
    public DataPermissionPolicyIdDomainValueObj getId() {
        return id;
    }

    /** 获取角色 ID。 */
    public RoleIdDomainValueObj getRoleId() {
        return roleId;
    }

    /** 获取资源 ID。 */
    public ResourceIdDomainValueObj getResourceId() {
        return resourceId;
    }

    /** 获取数据范围类型。 */
    public DataScopeTypeDomainEnum getScopeType() {
        return scopeType;
    }

    /** 获取作用域值列表。 */
    public List<String> getScopeValues() {
        return scopeValues;
    }

    /**
     * 更新数据范围类型与作用域值（含校验）。
     *
     * @param scopeType
     *        新数据范围类型
     * @param scopeValues
     *        新作用域值列表
     * @throws InvalidDataScopeExceptionDomainException
     *         校验不通过时抛出
     */
    public void updateScope(DataScopeTypeDomainEnum scopeType, List<String> scopeValues) {
        if (scopeType == null) {
            throw new IllegalArgumentException("数据范围类型不能为空");
        }
        List<String> normalized = normalizeScopeValues(scopeType, scopeValues);
        this.scopeType = scopeType;
        this.scopeValues = normalized;
    }

    private static List<String> normalizeScopeValues(DataScopeTypeDomainEnum scopeType, List<String> scopeValues) {
        List<String> normalized = scopeValues == null ? List.of()
                : scopeValues.stream().filter(value -> value != null && !value.isBlank()).toList();
        if (scopeType.requiresScopeValues() && normalized.isEmpty()) {
            throw new InvalidDataScopeExceptionDomainException(
                    "策略类型 " + scopeType.name() + " 必须配置非空的 scopeValues");
        }
        if (!scopeType.requiresScopeValues() && !normalized.isEmpty()) {
            throw new InvalidDataScopeExceptionDomainException(
                    "策略类型 " + scopeType.name() + " 不允许配置 scopeValues");
        }
        return normalized;
    }

}
