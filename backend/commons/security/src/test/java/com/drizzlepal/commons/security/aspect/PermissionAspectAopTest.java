package com.drizzlepal.commons.security.aspect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import com.drizzlepal.commons.security.PermissionAuditLogger;
import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.commons.security.PermissionDeniedException;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.commons.test.TestIo;

/**
 * 注解式权限控制的 AOP 集成测试：用真实的 AspectJ 代理验证切入点匹配与方法级/类级注解优先级，
 * 而不是直接调用切面内部方法。
 */
@ExtendWith(MockitoExtension.class)
class PermissionAspectAopTest {

    /**
     * 令牌上下文提供者（模拟当前登录用户）。
     */
    @Mock
    private TokenContextProvider tokenContextProvider;

    /**
     * 权限检查器（模拟授权结果）。
     */
    @Mock
    private PermissionChecker permissionChecker;

    /**
     * 权限审计日志记录器。
     */
    @Mock
    private PermissionAuditLogger permissionAuditLogger;

    @Test
    void methodAnnotationShouldAllowInvocationWhenGranted() {
        TestIo.input("token", "u1");
        TestIo.input("permission", "user:create");

        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("u1"));
        when(permissionChecker.isGranted("u1", "user:create")).thenReturn(true);

        SecuredService proxy = weave(new SecuredService());

        assertEquals("created", proxy.createUser());
        verify(permissionAuditLogger).logGranted("u1", "user:create", "权限校验通过（OR 逻辑）");

        TestIo.output("result", "created");
    }

    @Test
    void methodAnnotationShouldBlockInvocationWhenDenied() {
        TestIo.input("token", "u1");
        TestIo.input("permission", "user:create");

        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("u1"));
        when(permissionChecker.isGranted("u1", "user:create")).thenReturn(false);

        SecuredService proxy = weave(new SecuredService());

        PermissionDeniedException ex = assertThrows(PermissionDeniedException.class, proxy::createUser);

        assertEquals("无权访问资源，需要以下权限之一: user:create", ex.getMessage());
        verify(permissionAuditLogger).logDenied("u1", "user:create", "无权访问资源，需要以下权限之一: user:create");

        TestIo.output("exception", ex.getMessage());
    }

    @Test
    void classAnnotationShouldGuardEveryMethod() {
        TestIo.input("token", "u1");
        TestIo.input("permission", "admin:access");

        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("u1"));
        when(permissionChecker.isGranted("u1", "admin:access")).thenReturn(false);

        AdminService proxy = weave(new AdminService());

        PermissionDeniedException ex = assertThrows(PermissionDeniedException.class, proxy::read);

        assertEquals("无权访问资源，需要以下权限之一: admin:access", ex.getMessage());

        TestIo.output("exception", ex.getMessage());
    }

    @Test
    void methodAnnotationShouldOverrideClassAnnotation() {
        TestIo.input("token", "u1");
        TestIo.input("permission", "admin:write");

        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("u1"));
        when(permissionChecker.isGranted("u1", "admin:write")).thenReturn(true);

        AdminService proxy = weave(new AdminService());

        // 方法级注解生效时不会再校验类级 admin:access（该权限未授予），否则这里会抛异常
        assertEquals("written", proxy.write());
        verify(permissionAuditLogger).logGranted("u1", "admin:write", "权限校验通过（OR 逻辑）");

        TestIo.output("result", "written");
    }

    @Test
    void unannotatedMethodShouldNotBeIntercepted() {
        TestIo.input("annotation", "无");

        PlainService proxy = weave(new PlainService());

        assertEquals("pong", proxy.ping());
        verifyNoInteractions(tokenContextProvider, permissionChecker, permissionAuditLogger);

        TestIo.output("result", "pong");
    }

    private <T> T weave(T target) {
        AspectJProxyFactory factory = new AspectJProxyFactory(target);
        factory.addAspect(new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger));
        return factory.getProxy();
    }

    /**
     * 方法级注解的被测服务。
     */
    static class SecuredService {

        /**
         * 需要 user:create 权限。
         *
         * @return 固定返回值
         */
        @RequirePermission("user:create")
        public String createUser() {
            return "created";
        }

    }

    /**
     * 类级注解的被测服务。
     */
    @RequirePermission("admin:access")
    static class AdminService {

        /**
         * 继承类级权限。
         *
         * @return 固定返回值
         */
        public String read() {
            return "read";
        }

        /**
         * 方法级注解覆盖类级注解。
         *
         * @return 固定返回值
         */
        @RequirePermission("admin:write")
        public String write() {
            return "written";
        }

    }

    /**
     * 未加注解的被测服务。
     */
    static class PlainService {

        /**
         * 无需权限。
         *
         * @return 固定返回值
         */
        public String ping() {
            return "pong";
        }

    }

}
