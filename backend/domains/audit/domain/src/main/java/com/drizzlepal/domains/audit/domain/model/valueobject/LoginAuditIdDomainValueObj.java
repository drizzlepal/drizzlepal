package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

/** 认证审计记录 ID 值对象。 */
public class LoginAuditIdDomainValueObj extends AbstractDomainValueObject {

    /** 登录审计记录 ID 值。 */
    private final String value;

    /** 构造登录审计 ID。 */
    public LoginAuditIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("认证审计记录 ID 不能为空");
        }
        this.value = value;
    }

    /** 获取登录审计记录 ID 值。 */
    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        LoginAuditIdDomainValueObj that = (LoginAuditIdDomainValueObj) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
