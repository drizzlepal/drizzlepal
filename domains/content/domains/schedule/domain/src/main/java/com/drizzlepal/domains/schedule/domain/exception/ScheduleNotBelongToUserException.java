package com.drizzlepal.domains.schedule.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 日程不属于当前用户异常。 */
public class ScheduleNotBelongToUserException extends DomainException {

    public ScheduleNotBelongToUserException(String scheduleId) {
        super("日程不属于当前用户: " + scheduleId);
    }

}
