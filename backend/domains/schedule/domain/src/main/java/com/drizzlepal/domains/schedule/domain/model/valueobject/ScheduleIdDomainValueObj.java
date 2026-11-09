package com.drizzlepal.domains.schedule.domain.model.valueobject;

import java.util.Objects;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 日程标识。 */
public final class ScheduleIdDomainValueObj extends AbstractDomainValueObject {

    /** 日程标识值。 */
    private final String value;

    /**
     * 构造日程标识。
     *
     * @param value
     *        标识值
     */
    public ScheduleIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("日程标识不能为空");
        }
        this.value = value;
    }

    /** 获取日程标识值。 */
    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ScheduleIdDomainValueObj other)) {
            return false;
        }
        return Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
