package com.drizzlepal.domains.common.infrastructure.spring;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.logging.DomainLoggerAdapter;
import com.drizzlepal.domains.common.infrastructure.config.spring.CommonInfrastructureAutoConfiguration;

/**
 * {@link CommonInfrastructureAutoConfiguration} 自动装配行为测试： 验证默认 Bean 提供与
 * {@code @ConditionalOnMissingBean} 让位语义。
 */
class CommonInfrastructureAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CommonInfrastructureAutoConfiguration.class));

    @Test
    void registersDefaultBeansWhenAbsent() {
        TestIo.input("context", "empty");

        contextRunner.run(context -> {
            assertNotNull(context.getBean(DomainLogger.class));
            assertTrue(context.getBean(DomainLogger.class) instanceof DomainLoggerAdapter);
            MybatisPlusInterceptor interceptor = context.getBean(MybatisPlusInterceptor.class);
            assertTrue(interceptor.getInterceptors().stream().anyMatch(PaginationInnerInterceptor.class::isInstance));
        });

        TestIo.output("beans", "DomainLoggerAdapter + MybatisPlusInterceptor registered");
    }

    @Test
    void backsOffWhenCustomBeansExist() {
        TestIo.input("context", "with custom DomainLogger bean");

        contextRunner.withUserConfiguration(CustomDomainLoggerConfig.class).run(context -> {
            DomainLogger logger = context.getBean(DomainLogger.class);
            assertSame(CustomDomainLoggerConfig.INSTANCE, logger);
        });

        TestIo.output("bean", "custom DomainLogger kept, default backed off");
    }

    @Configuration
    static class CustomDomainLoggerConfig {

        static final DomainLogger INSTANCE = new CustomDomainLogger();

        @Bean
        public DomainLogger customDomainLogger() {
            return INSTANCE;
        }

    }

    static class CustomDomainLogger implements DomainLogger {

        @Override
        public void operation(String format, Object... args) {}

        @Override
        public void operation(Throwable throwable, String format, Object... args) {}

        @Override
        public void audit(String format, Object... args) {}

        @Override
        public void debug(String format, Object... args) {}

        @Override
        public void info(String format, Object... args) {}

        @Override
        public void warn(String format, Object... args) {}

        @Override
        public void error(String format, Object... args) {}

        @Override
        public void error(Throwable throwable, String format, Object... args) {}

    }

}
