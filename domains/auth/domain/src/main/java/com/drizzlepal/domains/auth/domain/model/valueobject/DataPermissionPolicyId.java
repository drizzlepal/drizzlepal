package com.drizzlepal.domains.auth.domain.model.valueobject;

public class DataPermissionPolicyId {

    private final String value;

    public DataPermissionPolicyId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("数据权限策略编码不能为空");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

}
