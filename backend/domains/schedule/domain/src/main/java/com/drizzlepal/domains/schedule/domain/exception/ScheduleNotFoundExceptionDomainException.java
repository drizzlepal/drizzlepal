package com.drizzlepal.domains.schedule.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 日程不存在异常。 */
public class ScheduleNotFoundExceptionDomainException extends DomainException {

    /** 构造日程不存在异常。 */
    public ScheduleNotFoundExceptionDomainException(String scheduleId) {
        super("日程不存在: " + scheduleId);
    }

}
