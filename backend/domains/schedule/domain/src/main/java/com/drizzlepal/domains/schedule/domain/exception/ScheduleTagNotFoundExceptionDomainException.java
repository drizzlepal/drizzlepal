package com.drizzlepal.domains.schedule.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 日程引用的标签不存在异常。 */
public class ScheduleTagNotFoundExceptionDomainException extends DomainException {

    /** 构造日程引用的标签不存在异常。 */
    public ScheduleTagNotFoundExceptionDomainException(String tagId) {
        super("日程引用的标签不存在: " + tagId);
    }

}
