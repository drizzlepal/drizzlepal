package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class UpdateResourceAppDto implements ApplicationDto {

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
     * 关联标签ID
     */
    private final String tagId;

    /**
     * 构造更新资源命令。
     *
     * @param id
     *        资源ID
     * @param type
     *        资源类型
     * @param name
     *        资源名称
     * @param tagId
     *        关联标签ID
     */
    public UpdateResourceAppDto(String id, String type, String name, String tagId) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.tagId = tagId;
    }

    /** 获取资源ID。 */
    public String getId() {
        return id;
    }

    /** 获取资源类型。 */
    public String getType() {
        return type;
    }

    /** 获取资源名称。 */
    public String getName() {
        return name;
    }

    /** 获取关联标签ID。 */
    public String getTagId() {
        return tagId;
    }

}
