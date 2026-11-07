package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class ResourceAppDto implements ApplicationDto {

    /**
     * 资源ID
     */
    private final String id;

    /**
     * 资源类型
     */
    private final String type;

    /**
     * 资源名称
     */
    private final String name;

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
     * 关联标签ID
     */
    private final String tagId;

    /**
     * 构造资源查询结果。
     *
     * @param id
     *        资源ID
     * @param type
     *        资源类型
     * @param name
     *        资源名称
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
     * @param tagId
     *        关联标签ID
     */
    public ResourceAppDto(String id, String type, String name, LocalDateTime createdAt, LocalDateTime updatedAt,
            String createdBy, String updatedBy, boolean builtIn, String tagId) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.builtIn = builtIn;
        this.tagId = tagId;
    }

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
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

    public boolean isBuiltIn() {
        return builtIn;
    }

    public String getTagId() {
        return tagId;
    }

}
