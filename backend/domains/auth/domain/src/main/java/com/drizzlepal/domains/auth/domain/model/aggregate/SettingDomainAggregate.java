package com.drizzlepal.domains.auth.domain.model.aggregate;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCodeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

/** 设置项聚合根。 */
public class SettingDomainAggregate extends AbstractAuditableAggregate {

    /** 设置项 ID。 */
    private final SettingIdDomainValueObj id;

    /** 设置项编码。 */
    private final SettingCodeDomainValueObj code;

    /** 设置项名称。 */
    private String name;

    /** 设置项描述。 */
    private String description;

    /** 设置项类型。 */
    private final SettingTypeDomainEnum settingType;

    /** SELECT 类型的选项列表，JSON 字符串格式 */
    private String options;

    /** 占位提示文本。 */
    private String placeholder;

    /** 是否必填。 */
    private boolean required;

    /** 排序值。 */
    private int sort;

    /** 关联的标签 ID 列表（内存态，不持久化到 setting 表） */
    private List<String> tagIds;

    /**
     * 构造设置项聚合根。
     *
     * @param id
     *        设置项ID
     * @param code
     *        设置项编码
     * @param name
     *        设置项名称
     * @param description
     *        设置项描述
     * @param settingType
     *        设置项类型
     * @param options
     *        SELECT类型选项列表（JSON格式）
     * @param placeholder
     *        占位提示文本
     * @param required
     *        是否必填
     * @param sort
     *        排序值
     */
    public SettingDomainAggregate(SettingIdDomainValueObj id, SettingCodeDomainValueObj code, String name,
            String description, SettingTypeDomainEnum settingType, String options, String placeholder, boolean required,
            int sort) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("设置项名称不能为空");
        }
        if (settingType == null) {
            throw new IllegalArgumentException("设置项类型不能为空");
        }
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.settingType = settingType;
        this.options = options;
        this.placeholder = placeholder;
        this.required = required;
        this.sort = sort;
        this.tagIds = List.of();
    }

    public SettingIdDomainValueObj getId() {
        return id;
    }

    public SettingCodeDomainValueObj getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public SettingTypeDomainEnum getSettingType() {
        return settingType;
    }

    public String getOptions() {
        return options;
    }

    public void setOptions(String options) {
        this.options = options;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

    public List<String> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<String> tagIds) {
        this.tagIds = tagIds != null ? List.copyOf(tagIds) : List.of();
    }

}
