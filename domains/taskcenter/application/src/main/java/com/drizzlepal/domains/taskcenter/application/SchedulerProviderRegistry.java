package com.drizzlepal.domains.taskcenter.application;

import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.port.SchedulerProvider;

/** 调度器实现注册表。 */
public interface SchedulerProviderRegistry {

    SchedulerProvider getRequired(SchedulerProviderType providerType);

}
