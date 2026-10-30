package com.drizzlepal.domains.schedule.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 日程不属于当前用户异常。 */
public class ScheduleNotBelongToUserExceptionDomainException extends DomainException {

    public ScheduleNotBelongToUserExceptionDomainException(String scheduleId) {
        super("日程不属于当前用户: " + scheduleId);
    }

}
