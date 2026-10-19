package com.drizzlepal.commons.rpc.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.apache.dubbo.config.ServiceConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.beans.factory.config.BeanPostProcessor;

import com.drizzlepal.commons.rpc.dubbo.DubboCurrentAccessTokenProvider;
import com.drizzlepal.commons.security.AuthorizationHeaderProvider;
import com.drizzlepal.commons.test.TestIo;

class RpcAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(RpcAutoConfiguration.class));

    @Test
    void registersDubboCurrentAccessTokenProvider() {
        contextRunner.run(context -> {
            DubboCurrentAccessTokenProvider provider = context.getBean("dubboCurrentAccessTokenProvider",
                    DubboCurrentAccessTokenProvider.class);
            TestIo.input("bean", "DubboCurrentAccessTokenProvider");
            TestIo.output("present", context.containsBean("dubboCurrentAccessTokenProvider"));
            TestIo.output("authorizationProviderCount",
                    context.getBeansOfType(AuthorizationHeaderProvider.class).size());
            assertNotNull(provider);
            assertEquals(1, context.getBeansOfType(AuthorizationHeaderProvider.class).size());
            assertSame(provider, context.getBean(AuthorizationHeaderProvider.class));
        });
    }

    @Test
    void customizesServiceFilterChain() {
        contextRunner.run(context -> {
            BeanPostProcessor postProcessor = context.getBean("drizzlepalDubboFilterBeanPostProcessor",
                    BeanPostProcessor.class);
            ServiceConfig<Object> serviceConfig = new ServiceConfig<>();

            postProcessor.postProcessAfterInitialization(serviceConfig, "serviceConfig");

            TestIo.input("bean", "ServiceConfig");
            TestIo.output("filter", serviceConfig.getFilter());
            assertEquals("-exception,drizzlepalExceptionFilter", serviceConfig.getFilter());
        });
    }

}
