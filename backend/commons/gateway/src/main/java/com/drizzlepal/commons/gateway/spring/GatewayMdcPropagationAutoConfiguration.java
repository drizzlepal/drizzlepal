package com.drizzlepal.commons.gateway.spring;

import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;

import com.drizzlepal.commons.gateway.reactive.MdcMapAccessor;
import com.drizzlepal.commons.logging.LogUtils;

import io.micrometer.context.ContextRegistry;
import reactor.core.publisher.Hooks;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnClass({ ContextRegistry.class, Hooks.class })
@ConditionalOnProperty(prefix = "drizzlepal.gateway", name = "mdc-propagation", havingValue = "true",
        matchIfMissing = true)
public class GatewayMdcPropagationAutoConfiguration {

    private static final AtomicBoolean INITIALIZED = new AtomicBoolean(false);

    @Bean
    static InitializingBean mdcPropagationInitializer() {
        return () -> {
            if (INITIALIZED.compareAndSet(false, true)) {
                ContextRegistry.getInstance().registerThreadLocalAccessor(new MdcMapAccessor());
                Hooks.enableAutomaticContextPropagation();
                LogUtils.info("MDC propagation enabled");
            }
        };
    }
}