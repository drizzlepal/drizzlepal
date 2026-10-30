package com.drizzlepal.domains.schedule.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 日程不存在异常。 */
public class ScheduleNotFoundExceptionDomainException extends DomainException {

    public ScheduleNotFoundExceptionDomainException(String scheduleId) {
        super("日程不存在: " + scheduleId);
    }

}
