package com.drizzlepal.domains.schedule.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 日程不存在异常。 */
public class ScheduleNotFoundException extends DomainException {

    public ScheduleNotFoundException(String scheduleId) {
        super("日程不存在: " + scheduleId);
    }

}
