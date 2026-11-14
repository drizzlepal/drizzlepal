package com.drizzlepal.domains.resume.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;

/** 简历模板聚合：布局 JSON + 展示配置；内置模板归属用户为空且 builtin 为 true，不可修改。 */
public class ResumeTemplateDomainAggregate extends AbstractAuditableAggregate {

    /**
     * 模板标识
     */
    private final ResumeTemplateIdDomainValueObj id;

    /**
     * 归属用户标识；内置模板为 null
     */
    private final String ownerId;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 模板描述
     */
    private String description;

    /**
     * 布局 JSON 字符串
     */
    private String layoutJson;

    /**
     * 是否内置模板
     */
    private boolean builtin;

    /**
     * 构造简历模板聚合。
     *
     * @param id
     *        模板标识
     * @param ownerId
     *        归属用户标识；内置模板为 null
     * @param name
     *        模板名称
     * @param description
     *        模板描述
     * @param layoutJson
     *        布局 JSON 字符串
     * @param builtin
     *        是否内置模板
     */
    public ResumeTemplateDomainAggregate(ResumeTemplateIdDomainValueObj id, String ownerId, String name,
            String description, String layoutJson, boolean builtin) {
        this.id = requireNotNull(id, "简历模板标识不能为空");
        this.ownerId = ownerId;
        this.name = requireText(name, "模板名称不能为空");
        this.description = description;
        this.layoutJson = requireText(layoutJson, "模板布局不能为空");
        this.builtin = builtin;
    }

    /** 获取模板标识。 */
    public ResumeTemplateIdDomainValueObj getId() {
        return id;
    }

    /** 获取归属用户标识。 */
    public String getOwnerId() {
        return ownerId;
    }

    /** 获取模板名称。 */
    public String getName() {
        return name;
    }

    /** 设置模板名称。 */
    public void setName(String name) {
        this.name = requireText(name, "模板名称不能为空");
    }

    /** 获取模板描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置模板描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取布局 JSON 字符串。 */
    public String getLayoutJson() {
        return layoutJson;
    }

    /** 设置布局 JSON 字符串。 */
    public void setLayoutJson(String layoutJson) {
        this.layoutJson = requireText(layoutJson, "模板布局不能为空");
    }

    /** 是否内置模板。 */
    public boolean isBuiltin() {
        return builtin;
    }

    /** 设置是否内置模板。 */
    public void setBuiltin(boolean builtin) {
        this.builtin = builtin;
    }

    /**
     * 更新模板基本信息（内置模板不可变更名称与布局）。
     *
     * @param name
     *        模板名称
     * @param description
     *        模板描述
     * @param layoutJson
     *        布局 JSON 字符串
     * @throws IllegalStateException
     *         内置模板不允许变更名称与布局
     */
    public void updateInfo(String name, String description, String layoutJson) {
        if (builtin) {
            throw new IllegalStateException("内置模板不允许变更名称与布局");
        }
        this.name = requireText(name, "模板名称不能为空");
        this.description = description;
        this.layoutJson = requireText(layoutJson, "模板布局不能为空");
    }

    /**
     * 标记为内置模板（仅限基础设施装配时调用）。
     */
    public void markBuiltin() {
        this.builtin = true;
    }

    /**
     * 断言当前模板非内置（内置模板禁止删除）。
     *
     * @throws IllegalStateException
     *         内置模板时抛出
     */
    public void assertNotBuiltin() {
        if (builtin) {
            throw new IllegalStateException("内置模板禁止删除");
        }
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private static <T> T requireNotNull(T value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

}
