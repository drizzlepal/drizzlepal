package com.drizzlepal.domains.schedule.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 日程时间范围非法异常。 */
public class InvalidScheduleTimeRangeException extends DomainException {

    public InvalidScheduleTimeRangeException() {
        super("日程结束时间不能早于开始时间");
    }

}
