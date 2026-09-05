package com.drizzlepal.domains.taskcenter.infrastructure.provider;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.taskcenter.application.SchedulerProviderRegistry;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.port.SchedulerProvider;

/** 默认调度器注册表。 */
public class DefaultSchedulerProviderRegistry implements SchedulerProviderRegistry {

    private final Map<SchedulerProviderType, SchedulerProvider> providerMap = new EnumMap<>(
            SchedulerProviderType.class);

    public DefaultSchedulerProviderRegistry(List<SchedulerProvider> schedulerProviders) {
        for (SchedulerProvider schedulerProvider : schedulerProviders) {
            providerMap.put(schedulerProvider.getProviderType(), schedulerProvider);
        }
    }

    @Override
    public SchedulerProvider getRequired(SchedulerProviderType providerType) {
        SchedulerProvider schedulerProvider = providerMap.get(providerType);
        if (schedulerProvider == null) {
            throw new IllegalArgumentException("调度器实现不存在: " + providerType);
        }
        return schedulerProvider;
    }

}
