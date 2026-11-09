package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.Set;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class RoleAppDto implements ApplicationDto {

    /**
     * 角色ID
     */
    private final String id;

    /**
     * 角色名称
     */
    private final String name;

    /**
     * 角色状态
     */
    private final String status;

    /**
     * 权限ID集合
     */
    private final Set<String> permissionIds;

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
     * 是否内建
     */
    private final boolean builtIn;

    /**
     * 构造角色查询结果。
     *
     * @param id
     *        角色ID
     * @param name
     *        角色名称
     * @param status
     *        角色状态
     * @param permissionIds
     *        权限ID集合
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     * @param createdBy
     *        创建人
     * @param updatedBy
     *        更新人
     * @param builtIn
     *        是否内建
     */
    public RoleAppDto(String id, String name, String status, Set<String> permissionIds, LocalDateTime createdAt,
            LocalDateTime updatedAt, String createdBy, String updatedBy, boolean builtIn) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.permissionIds = permissionIds;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.builtIn = builtIn;
    }

    /** 获取角色ID。 */
    public String getId() {
        return id;
    }

    /** 获取角色名称。 */
    public String getName() {
        return name;
    }

    /** 获取角色状态。 */
    public String getStatus() {
        return status;
    }

    /** 获取权限ID集合。 */
    public Set<String> getPermissionIds() {
        return permissionIds;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 获取更新时间。 */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /** 获取创建人。 */
    public String getCreatedBy() {
        return createdBy;
    }

    /** 获取更新人。 */
    public String getUpdatedBy() {
        return updatedBy;
    }

    /** 是否内建。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

}
