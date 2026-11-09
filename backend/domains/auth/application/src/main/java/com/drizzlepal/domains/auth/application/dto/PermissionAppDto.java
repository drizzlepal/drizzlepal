package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.Set;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class PermissionAppDto implements ApplicationDto {

    /**
     * 权限ID
     */
    private final String id;

    /**
     * 权限名称
     */
    private final String name;

    /**
     * 资源ID集合
     */
    private final Set<String> resourceIds;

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
     * 构造权限查询结果。
     *
     * @param id
     *        权限ID
     * @param name
     *        权限名称
     * @param resourceIds
     *        资源ID集合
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
    public PermissionAppDto(String id, String name, Set<String> resourceIds, LocalDateTime createdAt,
            LocalDateTime updatedAt, String createdBy, String updatedBy, boolean builtIn) {
        this.id = id;
        this.name = name;
        this.resourceIds = resourceIds;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.builtIn = builtIn;
    }

    /** 获取权限ID。 */
    public String getId() {
        return id;
    }

    /** 获取权限名称。 */
    public String getName() {
        return name;
    }

    /** 获取资源ID集合。 */
    public Set<String> getResourceIds() {
        return resourceIds;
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
