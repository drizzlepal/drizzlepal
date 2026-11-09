package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateOrganizationAppDto implements ApplicationDto {

    /**
     * 组织ID
     */
    private final String id;

    /**
     * 组织名称
     */
    private final String name;

    /**
     * 父组织ID
     */
    private final String parentId;

    /**
     * 排序值
     */
    private final Integer sort;

    /**
     * 描述
     */
    private final String description;

    /**
     * 标签ID列表
     */
    private final List<String> tagIds;

    /**
     * 构造更新组织命令。
     *
     * @param id
     *        组织ID
     * @param name
     *        组织名称
     * @param parentId
     *        父组织ID
     * @param sort
     *        排序值
     * @param description
     *        描述
     * @param tagIds
     *        标签ID列表
     */
    public UpdateOrganizationAppDto(String id, String name, String parentId, Integer sort, String description,
            List<String> tagIds) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.sort = sort;
        this.description = description;
        this.tagIds = tagIds;
    }

    /** 获取组织ID。 */
    public String getId() {
        return id;
    }

    /** 获取组织名称。 */
    public String getName() {
        return name;
    }

    /** 获取父组织ID。 */
    public String getParentId() {
        return parentId;
    }

    /** 获取排序值。 */
    public Integer getSort() {
        return sort;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取标签ID列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

}
