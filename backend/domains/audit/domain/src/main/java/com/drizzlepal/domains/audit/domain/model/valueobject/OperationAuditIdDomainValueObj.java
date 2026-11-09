package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

/** 操作审计记录 ID 值对象。 */
public class OperationAuditIdDomainValueObj extends AbstractDomainValueObject {

    /** 操作审计记录 ID 值。 */
    private final String value;

    /** 构造操作审计 ID。 */
    public OperationAuditIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("操作审计记录 ID 不能为空");
        }
        this.value = value;
    }

    /** 获取操作审计记录 ID 值。 */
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
        OperationAuditIdDomainValueObj that = (OperationAuditIdDomainValueObj) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
