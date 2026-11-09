package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

/** 运行日志记录 ID 值对象。 */
public class RuntimeLogIdDomainValueObj extends AbstractDomainValueObject {

    /** 运行日志记录 ID 值。 */
    private final Long value;

    /** 构造运行日志记录 ID。 */
    public RuntimeLogIdDomainValueObj(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("运行日志记录 ID 不能为空");
        }
        this.value = value;
    }

    /** 获取运行日志记录 ID 值。 */
    public Long getValue() {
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
        RuntimeLogIdDomainValueObj that = (RuntimeLogIdDomainValueObj) o;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
