package com.drizzlepal.domains.resume.infrastructure.controller.response;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 简历模板响应。 */
public class TemplateInfraResult implements InfrastructureResponse {

    /**
     * 模板 ID。
     */
    private final String id;

    /**
     * 模板名称。
     */
    private final String name;

    /**
     * 模板描述。
     */
    private final String description;

    /**
     * 布局 JSON 字符串。
     */
    private final String layout;

    /**
     * 是否内置模板。
     */
    private final boolean builtin;

    /**
     * 创建时间。
     */
    private final LocalDateTime createdAt;

    /**
     * 构造简历模板响应。
     *
     * @param id
     *        模板 ID
     * @param name
     *        模板名称
     * @param description
     *        模板描述
     * @param layout
     *        布局 JSON 字符串
     * @param builtin
     *        是否内置模板
     * @param createdAt
     *        创建时间
     */
    public TemplateInfraResult(String id, String name, String description, String layout, boolean builtin,
            LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.layout = layout;
        this.builtin = builtin;
        this.createdAt = createdAt;
    }

    /** 获取模板 ID。 */
    public String getId() {
        return id;
    }

    /** 获取模板名称。 */
    public String getName() {
        return name;
    }

    /** 获取模板描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取布局 JSON 字符串。 */
    public String getLayout() {
        return layout;
    }

    /** 是否是否内置模板。 */
    public boolean isBuiltin() {
        return builtin;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

}
