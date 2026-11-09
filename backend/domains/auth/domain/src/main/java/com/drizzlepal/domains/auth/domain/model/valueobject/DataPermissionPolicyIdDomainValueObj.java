package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

public class DataPermissionPolicyIdDomainValueObj extends AbstractDomainValueObject {

    /** 数据权限策略 ID 值。 */
    private final String value;

    /**
     * 构造数据权限策略ID值对象。
     *
     * @param value
     *        数据权限策略编码
     */
    public DataPermissionPolicyIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("数据权限策略编码不能为空");
        }
        this.value = value;
    }

    /** 获取数据权限策略 ID 值。 */
    public String getValue() {
        return value;
    }

}
