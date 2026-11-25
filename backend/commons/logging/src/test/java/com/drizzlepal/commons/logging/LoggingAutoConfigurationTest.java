package com.drizzlepal.commons.logging;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

import com.drizzlepal.commons.logging.sink.AuditLogOutputStrategy;
import com.drizzlepal.commons.logging.sink.LogAspect;
import com.drizzlepal.commons.logging.sink.LogOutputStrategies;
import com.drizzlepal.commons.logging.sink.LogOutputStrategy;
import com.drizzlepal.commons.logging.sink.RecordPolicyChecker;
import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.audit.application.dto.RuntimeLogAppDto;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;

import ch.qos.logback.core.Context;

import org.junit.jupiter.api.AfterEach;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LoggingAutoConfigurationTest {

    private static final String STRATEGY_NAME = "logging-auto-config-test";

    @AfterEach
    void cleanup() {
        LogOutputStrategies.unregister(STRATEGY_NAME);
    }

    @Test
    void shouldRegisterStrategyBeansAfterSingletonsInstantiated() {
        LogOutputStrategy strategy = new LogOutputStrategy() {
            @Override
            public String name() {
                return STRATEGY_NAME;
            }

            @Override
            public void start(Context context) {
                // no-op
            }

            @Override
            public void output(ch.qos.logback.classic.spi.ILoggingEvent event) {
                // no-op
            }
        };
        LogOutputStrategyBeanRegistrar registrar = new LogOutputStrategyBeanRegistrar(List.of(strategy));
        TestIo.input("strategy", STRATEGY_NAME);
        registrar.afterSingletonsInstantiated();
        TestIo.output("resolved", LogOutputStrategies.find(STRATEGY_NAME).isPresent());
        assertTrue(LogOutputStrategies.find(STRATEGY_NAME).isPresent());
        strategy.stop();
        assertEquals(STRATEGY_NAME, strategy.name());
    }

    @Test
    void shouldBuildAutoConfigurationBeans() {
        LogOutputStrategyAutoConfiguration configuration = new LogOutputStrategyAutoConfiguration();
        RecordPolicyChecker checker = configuration.auditRecordPolicyChecker();
        assertNotNull(checker);
        LogAspect aspect = configuration.logAspect(checker, true);
        assertNotNull(aspect);
        LogOutputStrategyBeanRegistrar registrar = configuration.logOutputStrategyBeanRegistrar(List.of());
        assertNotNull(registrar);
        AuditLogOutputStrategy auditStrategy = configuration.auditLogOutputStrategy("test-app",
                mock(LogRpcApi.class));
        TestIo.input("model", "test-app");
        TestIo.output("auditStrategyName", auditStrategy.name());
        assertNotNull(auditStrategy);
    }

    @Test
    void shouldBridgeRuntimeLogIntoAuditIngest() {
        AuditIngestAppService ingest = mock(AuditIngestAppService.class);
        AuditRuntimeLogAutoConfiguration configuration = new AuditRuntimeLogAutoConfiguration();
        RuntimeLogBuffer buffer = configuration.runtimeLogBuffer(ingest);
        assertNotNull(buffer);
        RuntimeLog runtimeLog = new RuntimeLog();
        runtimeLog.setMessage("hello");
        TestIo.input("message", "hello");
        buffer.enqueueRuntime(runtimeLog);
        TestIo.output("enqueued", true);
        verify(ingest).enqueueRuntime(any(RuntimeLogAppDto.class));
    }

    @Test
    void shouldStartAndStopRuntimeLogCollectorMount() {
        RuntimeLogBuffer buffer = mock(RuntimeLogBuffer.class);
        RuntimeLogCollectorMountInfraConfig mount = new RuntimeLogCollectorMountInfraConfig(buffer, "svc-test");
        TestIo.input("service", "svc-test");
        mount.start();
        TestIo.output("running", mount.isRunning());
        assertTrue(mount.isRunning());
        mount.stop();
        assertFalse(mount.isRunning());
    }

    @Test
    void shouldResolveApplicationNameFromEnvironment() {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("test",
                java.util.Map.of("spring.application.name", "my-app")));
        RuntimeLogBuffer buffer = mock(RuntimeLogBuffer.class);
        AuditRuntimeLogAutoConfiguration configuration = new AuditRuntimeLogAutoConfiguration();
        RuntimeLogCollectorMountInfraConfig mount = configuration.runtimeLogCollectorMount(buffer, environment);
        TestIo.input("applicationName", "my-app");
        TestIo.output("mounted", mount != null);
        assertNotNull(mount);
        StandardEnvironment defaultEnvironment = new StandardEnvironment();
        RuntimeLogCollectorMountInfraConfig defaultMount = configuration.runtimeLogCollectorMount(buffer,
                defaultEnvironment);
        assertNotNull(defaultMount);
    }

    @Test
    void shouldRoundTripAppenderHandleConfig() {
        AppenderHandleInfraConfig handle = new AppenderHandleInfraConfig(null, null);
        ch.qos.logback.classic.Logger logger = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory
                .getLogger("handle-test");
        handle.setLogger(logger);
        TestIo.input("loggerName", "handle-test");
        TestIo.output("loggerName", handle.getLogger().getName());
        assertEquals("handle-test", handle.getLogger().getName());
        assertNull(handle.getAppender());
        handle.setAppender(null);
        assertNull(handle.getAppender());
    }

}
