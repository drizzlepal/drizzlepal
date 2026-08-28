package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

public class SettingEntry extends AbstractAuditableAggregate {

    private final String settingKey;

    private final SettingScopeType scopeType;

    private final String scopeId;

    private final String valueJson;

    public SettingEntry(String settingKey, SettingScopeType scopeType, String scopeId, String valueJson) {
        if (settingKey == null || settingKey.isBlank()) {
            throw new IllegalArgumentException("设置键不能为空");
        }
        if (scopeType == null) {
            throw new IllegalArgumentException("设置范围不能为空");
        }
        if (scopeType == SettingScopeType.USER && (scopeId == null || scopeId.isBlank())) {
            throw new IllegalArgumentException("用户级设置必须指定用户ID");
        }
        this.settingKey = settingKey;
        this.scopeType = scopeType;
        this.scopeId = normalize(scopeId);
        this.valueJson = normalize(valueJson);
    }

    public String getSettingKey() {
        return settingKey;
    }

    public SettingScopeType getScopeType() {
        return scopeType;
    }

    public String getScopeId() {
        return scopeId;
    }

    public String getValueJson() {
        return valueJson;
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

}
