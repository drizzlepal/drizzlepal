package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.List;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class DataPermissionPolicyAppDto implements ApplicationDto {

    /**
     * 策略ID
     */
    private final String id;

    /**
     * 角色ID
     */
    private final String roleId;

    /**
     * 资源ID
     */
    private final String resourceId;

    /**
     * 数据范围类型
     */
    private final String scopeType;

    /**
     * 数据范围值列表
     */
    private final List<String> scopeValues;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private final LocalDateTime updatedAt;

    /**
     * 创建人
     */
    private final String createdBy;

    /**
     * 更新人
     */
    private final String updatedBy;

    /**
     * 构造数据权限策略查询结果。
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
     *        数据范围值列表
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     */
    public DataPermissionPolicyAppDto(String id, String roleId, String resourceId, String scopeType,
            List<String> scopeValues, LocalDateTime createdAt, LocalDateTime updatedAt, String createdBy,
            String updatedBy) {
        this.id = id;
        this.roleId = roleId;
        this.resourceId = resourceId;
        this.scopeType = scopeType;
        this.scopeValues = scopeValues;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
    }

    public String getId() {
        return id;
    }

    public String getRoleId() {
        return roleId;
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getScopeType() {
        return scopeType;
    }

    public List<String> getScopeValues() {
        return scopeValues;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

}
