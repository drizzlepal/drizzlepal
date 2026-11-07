package com.drizzlepal.commons.rpc.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.lang.NonNull;
import org.springframework.beans.factory.config.BeanPostProcessor;

import com.drizzlepal.commons.rpc.dubbo.DubboCurrentAccessTokenProvider;
import org.apache.dubbo.config.AbstractInterfaceConfig;
import org.apache.dubbo.config.AbstractServiceConfig;

@AutoConfiguration
public class RpcAutoConfiguration {

    /**
     * Dubbo 提供方默认过滤器链：先启用 drizzlepal 业务异常过滤器，再禁用 Dubbo 默认异常过滤器
     */
    private static final String PROVIDER_FILTER_CHAIN = "-exception,drizzlepalExceptionFilter";

    @Bean
    @ConditionalOnMissingBean
    public DubboCurrentAccessTokenProvider dubboCurrentAccessTokenProvider() {
        return new DubboCurrentAccessTokenProvider();
    }

    @Bean
    public BeanPostProcessor drizzlepalDubboFilterBeanPostProcessor() {
        return new BeanPostProcessor() {

            @Override
            public Object postProcessAfterInitialization(@NonNull Object bean, @NonNull String beanName) {
                if (bean instanceof AbstractServiceConfig serviceConfig) {
                    applyProviderFilter(serviceConfig);
                }
                return bean;
            }

            private void applyProviderFilter(AbstractInterfaceConfig providerConfig) {
                String existingFilter = providerConfig.getFilter();
                if (existingFilter == null || existingFilter.isBlank()) {
                    providerConfig.setFilter(PROVIDER_FILTER_CHAIN);
                    return;
                }
                if (existingFilter.contains("drizzlepalExceptionFilter")) {
                    return;
                }
                providerConfig.setFilter(existingFilter + ",drizzlepalExceptionFilter,-exception");
            }
        };
    }

}
