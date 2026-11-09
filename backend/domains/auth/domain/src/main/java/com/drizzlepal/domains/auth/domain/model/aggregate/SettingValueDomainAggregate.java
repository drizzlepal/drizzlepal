package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeTypeDomainEnum;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

/** 设置值实体。 */
public class SettingValueDomainAggregate extends AbstractAuditableAggregate {

    /** 设置值 ID。 */
    private final String id;

    /** 关联设置项 ID。 */
    private final String settingId;

    /** 设置范围类型。 */
    private final SettingScopeTypeDomainEnum scopeType;

    /** 作用域 ID（用户级时为用户 ID，系统级可为空）。 */
    private final String scopeId;

    /** 设置值。 */
    private String value;

    /**
     * 构造设置值实体。
     *
     * @param id
     *        设置值ID
     * @param settingId
     *        关联设置项ID
     * @param scopeType
     *        设置范围类型
     * @param scopeId
     *        作用域ID（用户级时为用户ID，系统级可为空）
     * @param value
     *        设置值
     */
    public SettingValueDomainAggregate(String id, String settingId, SettingScopeTypeDomainEnum scopeType,
            String scopeId, String value) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("设置值 ID 不能为空");
        }
        if (settingId == null || settingId.isBlank()) {
            throw new IllegalArgumentException("设置项 ID 不能为空");
        }
        if (scopeType == null) {
            throw new IllegalArgumentException("设置范围不能为空");
        }
        if (scopeType == SettingScopeTypeDomainEnum.USER && (scopeId == null || scopeId.isBlank())) {
            throw new IllegalArgumentException("用户级设置必须指定用户ID");
        }
        this.id = id;
        this.settingId = settingId;
        this.scopeType = scopeType;
        this.scopeId = normalize(scopeId);
        this.value = normalize(value);
    }

    /** 获取设置值 ID。 */
    public String getId() {
        return id;
    }

    /** 获取关联设置项 ID。 */
    public String getSettingId() {
        return settingId;
    }

    /** 获取设置范围类型。 */
    public SettingScopeTypeDomainEnum getScopeType() {
        return scopeType;
    }

    /** 获取作用域 ID。 */
    public String getScopeId() {
        return scopeId;
    }

    /** 获取设置值。 */
    public String getValue() {
        return value;
    }

    /** 设置设置值。 */
    public void setValue(String value) {
        this.value = normalize(value);
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

}
