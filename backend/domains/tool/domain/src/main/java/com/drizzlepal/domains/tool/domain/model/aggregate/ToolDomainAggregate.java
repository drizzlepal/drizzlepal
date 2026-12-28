package com.drizzlepal.domains.tool.domain.model.aggregate;

import java.util.List;
import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.tool.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.tool.domain.model.enums.ToolCategoryDomainEnum;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;

/** 工具聚合：系统内置工具的元信息（编码/加解密/格式化/图片等）。 */
public class ToolDomainAggregate extends AbstractAuditableAggregate {

    /** 工具标识。 */
    private final ToolIdDomainValueObj id;

    /** 稳定工具编码（前端据以选择实现与后端执行器路由，唯一）。 */
    private final String code;

    /** 工具名。 */
    private String name;

    /** 描述。 */
    private String description;

    /** 类别。 */
    private ToolCategoryDomainEnum category;

    /** 图标：内容管理附件引用（{@code att:<attachmentId>}）或外链 URL。 */
    private String icon;

    /** 是否启用（停用后用户侧不展示、不可执行）。 */
    private boolean enabled;

    /** 排序值（升序）。 */
    private int sortOrder;

    /** 系统内置工具不可删除、编码不可变。 */
    private boolean builtIn;

    /** 标签标识列表。 */
    private List<String> tagIds;

    /**
     * 构造工具聚合。
     *
     * @param id
     *        工具标识
     * @param code
     *        稳定工具编码
     * @param name
     *        工具名
     * @param description
     *        描述
     * @param category
     *        类别
     * @param icon
     *        图标引用
     * @param enabled
     *        是否启用
     * @param sortOrder
     *        排序值
     * @param builtIn
     *        是否系统内置
     * @param tagIds
     *        标签标识列表
     */
    public ToolDomainAggregate(ToolIdDomainValueObj id, String code, String name, String description,
            ToolCategoryDomainEnum category, String icon, boolean enabled, int sortOrder, boolean builtIn,
            List<String> tagIds) {
        this.id = Objects.requireNonNull(id, "工具标识不能为空");
        this.code = requireText(code, "工具编码不能为空");
        this.name = requireText(name, "工具名不能为空");
        this.description = description;
        this.category = category == null ? ToolCategoryDomainEnum.ENCODING : category;
        this.icon = icon;
        this.enabled = enabled;
        this.sortOrder = sortOrder;
        this.builtIn = builtIn;
        this.tagIds = normalizeTagIds(tagIds);
    }

    /** 获取工具标识。 */
    public ToolIdDomainValueObj getId() {
        return id;
    }

    /** 获取稳定工具编码。 */
    public String getCode() {
        return code;
    }

    /** 获取工具名。 */
    public String getName() {
        return name;
    }

    /** 设置工具名。 */
    public void setName(String name) {
        this.name = requireText(name, "工具名不能为空");
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取类别。 */
    public ToolCategoryDomainEnum getCategory() {
        return category;
    }

    /** 设置类别。 */
    public void setCategory(ToolCategoryDomainEnum category) {
        this.category = category == null ? ToolCategoryDomainEnum.ENCODING : category;
    }

    /** 获取图标引用。 */
    public String getIcon() {
        return icon;
    }

    /** 设置图标引用。 */
    public void setIcon(String icon) {
        this.icon = icon;
    }

    /** 是否启用。 */
    public boolean isEnabled() {
        return enabled;
    }

    /** 设置是否启用。 */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** 获取排序值。 */
    public int getSortOrder() {
        return sortOrder;
    }

    /** 设置排序值。 */
    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    /** 是否系统内置。 */
    public boolean isBuiltIn() {
        return builtIn;
    }

    /** 获取标签标识列表。 */
    public List<String> getTagIds() {
        return tagIds;
    }

    /** 设置标签标识列表。 */
    public void setTagIds(List<String> tagIds) {
        this.tagIds = normalizeTagIds(tagIds);
    }

    /** 内置工具不可删除；返回可删除判定（内置且无删除内置权限时不可删）。 */
    public void assertDeletable(boolean canDeleteBuiltIn) {
        if (builtIn && !canDeleteBuiltIn) {
            throw new BuiltInEntityProtectedExceptionDomainException("工具", id.getValue());
        }
    }

    private List<String> normalizeTagIds(List<String> tagIds) {
        if (tagIds == null) {
            return List.of();
        }
        return tagIds.stream().filter(Objects::nonNull).filter(tagId -> !tagId.isBlank()).distinct().toList();
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

}
