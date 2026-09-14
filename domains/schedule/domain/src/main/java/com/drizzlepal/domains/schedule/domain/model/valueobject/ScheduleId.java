package com.drizzlepal.domains.schedule.domain.model.valueobject;

import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 日程标识。 */
public final class ScheduleId extends AbstractDomainValueObject {

    private final String value;

    /**
     * 构造日程标识。
     *
     * @param value
     *        标识值
     */
    public ScheduleId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("日程标识不能为空");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ScheduleId other)) {
            return false;
        }
        return Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
