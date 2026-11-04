package com.drizzlepal.commons.logging;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.logging.sink.LogAspect;
import com.drizzlepal.commons.logging.sink.RecordPolicyChecker;
import com.drizzlepal.commons.test.TestIo;

import jakarta.servlet.http.HttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link LogAspect} 参数脱敏单元测试。
 *
 * <p>
 * {@link jakarta.servlet.http.HttpServletRequest} 等容器型参数一旦被 fastjson2 反射
 * 序列化，会调用 {@code getAsyncContext()} 等非法方法抛 {@link IllegalStateException}，
 * 异常从切面 finally 块外泄会造成业务请求 500。本用例验证切面把这些参数替换为占位
 * 描述后照常记录追踪日志，且业务方法返回值不受影响。
 * </p>
 */
class LogAspectTest {

    private static final Logger LOG_ASPECT_LOGGER = (Logger) LoggerFactory.getLogger(LogAspect.class);

    private ListAppender<ILoggingEvent> listAppender;

    @BeforeEach
    void attachAppender() {
        listAppender = new ListAppender<>();
        listAppender.start();
        LOG_ASPECT_LOGGER.addAppender(listAppender);
        LOG_ASPECT_LOGGER.setLevel(ch.qos.logback.classic.Level.INFO);
    }

    @AfterEach
    void detachAppender() {
        LOG_ASPECT_LOGGER.detachAppender(listAppender);
    }

    /** 模拟 Servlet 容器实现：对象在非 jakarta.servlet 包下（如同 Tomcat RequestFacade）。 */
    private HttpServletRequest servletRequestStub() {
        return (HttpServletRequest) Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),
                new Class<?>[] { HttpServletRequest.class }, (proxy, method, args) -> null);
    }

    @Test
    void shouldSanitizeServletParamAndRecordTrace() {
        TestIo.input("method", "login");
        TestIo.input("params", "LoginCommand + jdkProxyHttpServletRequest");
        LoginTarget loginTarget = new LoginTarget();
        AspectJProxyFactory factory = new AspectJProxyFactory(loginTarget);
        factory.setProxyTargetClass(true);
        factory.addAspect(new LogAspect(new RecordPolicyChecker()));
        LoginTarget proxy = factory.getProxy();

        HttpServletRequest request = servletRequestStub();
        assertDoesNotThrow(() -> proxy.login(new LoginTarget.LoginCommand("admin"), request));
        assertDoesNotThrow(() -> proxy.login(new LoginTarget.LoginCommand("admin"), request));

        List<String> messages = new ArrayList<>();
        for (ILoggingEvent event : listAppender.list) {
            messages.add(event.getFormattedMessage());
        }
        String json = String.join("\n", messages);
        // Servlet 类型参数被替换为占位描述,不再被 fastjson2 反射序列化
        assertTrue(json.contains("LoginCommand"), "应包含可序列化参数的值: " + json);
        assertTrue(json.contains("跳过不可序列化参数"), "Servlet 参数应替换为占位描述: " + json);
        assertTrue(json.contains("requestRecord"), "应包含请求记录: " + json);
        TestIo.output("tracedRecords", messages.size());
        TestIo.output("sanitized", String.valueOf(json.contains("跳过不可序列化参数")));
    }

    /** 被 @TraceLog 切面代理的目标方法集（方法内不触碰任何 logback logger 洁癖）。 */
    static class LoginTarget {

        record LoginCommand(String username) {

        }

        @TraceLog
        String login(LoginCommand command, HttpServletRequest request) {
            return "login-ok:" + command.username();
        }

    }

}
