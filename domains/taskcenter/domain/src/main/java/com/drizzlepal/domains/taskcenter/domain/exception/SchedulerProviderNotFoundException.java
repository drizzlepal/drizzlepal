package com.drizzlepal.domains.taskcenter.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 调度器实现不存在。 */
public class SchedulerProviderNotFoundException extends DomainException {

    public SchedulerProviderNotFoundException(String providerType) {
        super("调度器实现不存在: " + providerType);
    }

}
