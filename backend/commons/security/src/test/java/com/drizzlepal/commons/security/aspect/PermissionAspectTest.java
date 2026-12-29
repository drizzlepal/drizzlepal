package com.drizzlepal.commons.security.aspect;

import com.drizzlepal.commons.security.PermissionAuditLogger;
import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.commons.security.PermissionDeniedException;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.commons.test.TestIo;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PermissionAspectTest {

    @Mock
    TokenContextProvider tokenContextProvider;

    @Mock
    PermissionChecker permissionChecker;

    @Mock
    PermissionAuditLogger permissionAuditLogger;

    @Test
    void checkPermissionShouldFallBackToAnonymousUserWhenTokenMissing() throws NoSuchMethodException {
        TestIo.input("token", "absent");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());
        when(permissionChecker.isGranted("anonymous.user", "user:create")).thenReturn(false);

        PermissionAspect aspect = new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);

        Method method = Target.class.getMethod("methodWithPermission");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);

        PermissionDeniedException ex = assertThrows(PermissionDeniedException.class,
                () -> aspect.checkPermission(null, annotation));
        TestIo.output("exception", ex.getMessage());
        TestIo.output("subject", ex.getResourceId());
        assertEquals("无权访问资源，需要以下权限之一: user:create", ex.getMessage());
        assertEquals("user:create", ex.getResourceId());
        verify(permissionAuditLogger).logDenied("anonymous.user", "user:create", ex.getMessage());
    }

    @Test
    void checkPermissionShouldPassWhenAnonymousHoldsPermission() throws NoSuchMethodException {
        TestIo.input("token", "absent");
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.empty());
        when(permissionChecker.isGranted("anonymous.user", "user:create")).thenReturn(true);

        PermissionAspect aspect = new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);

        Method method = Target.class.getMethod("methodWithPermission");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);

        assertDoesNotThrow(() -> aspect.checkPermission(null, annotation));
        TestIo.output("granted", "true");
        verify(permissionAuditLogger).logGranted("anonymous.user", "user:create", "权限校验通过（OR 逻辑）");
    }

    @Test
    void checkPermissionShouldNotThrowWhenPermissionGranted() throws NoSuchMethodException {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user1"));
        when(permissionChecker.isGranted("user1", "user:create")).thenReturn(true);

        PermissionAspect aspect = new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);

        Method method = Target.class.getMethod("methodWithPermission");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);

        assertDoesNotThrow(() -> aspect.checkPermission(null, annotation));
        verify(permissionAuditLogger).logGranted("user1", "user:create", "权限校验通过（OR 逻辑）");
    }

    @Test
    void checkPermissionShouldThrowWhenPermissionDenied() throws NoSuchMethodException {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user1"));
        when(permissionChecker.isGranted("user1", "user:create")).thenReturn(false);

        PermissionAspect aspect = new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);

        Method method = Target.class.getMethod("methodWithPermission");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);

        PermissionDeniedException ex = assertThrows(PermissionDeniedException.class,
                () -> aspect.checkPermission(null, annotation));
        assertEquals("无权访问资源，需要以下权限之一: user:create", ex.getMessage());
        verify(permissionAuditLogger).logDenied("user1", "user:create", "无权访问资源，需要以下权限之一: user:create");
    }

    @Test
    void checkPermissionShouldWorkWithRequireAllTrue() throws NoSuchMethodException {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user1"));
        when(permissionChecker.isGranted("user1", "user:read")).thenReturn(true);
        when(permissionChecker.isGranted("user1", "user:write")).thenReturn(true);

        PermissionAspect aspect = new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);

        Method method = Target.class.getMethod("methodWithRequireAll");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);

        assertDoesNotThrow(() -> aspect.checkPermission(null, annotation));
        verify(permissionAuditLogger).logGranted("user1", "user:read,user:write", "全部权限校验通过（AND 逻辑）");
    }

    @Test
    void checkPermissionShouldThrowWhenRequireAllButOneDenied() throws NoSuchMethodException {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user1"));
        when(permissionChecker.isGranted("user1", "user:read")).thenReturn(true);
        when(permissionChecker.isGranted("user1", "user:write")).thenReturn(false);

        PermissionAspect aspect = new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);

        Method method = Target.class.getMethod("methodWithRequireAll");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);

        PermissionDeniedException ex = assertThrows(PermissionDeniedException.class,
                () -> aspect.checkPermission(null, annotation));
        assertEquals("无权访问资源: user:write（需同时满足所有权限）", ex.getMessage());
        verify(permissionAuditLogger).logDenied("user1", "user:write", "无权访问资源: user:write（需同时满足所有权限）");
    }

    @Test
    void checkPermissionShouldUseCustomMessage() throws NoSuchMethodException {
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user1"));
        when(permissionChecker.isGranted("user1", "user:update")).thenReturn(false);

        PermissionAspect aspect = new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);

        Method method = Target.class.getMethod("methodWithMessage");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);

        PermissionDeniedException ex = assertThrows(PermissionDeniedException.class,
                () -> aspect.checkPermission(null, annotation));
        assertEquals("自定义错误消息", ex.getMessage());
    }

    @Test
    void checkPermissionShouldSkipWhenNoPermissionsSpecified() throws NoSuchMethodException {
        PermissionAspect aspect = new PermissionAspect(tokenContextProvider, permissionChecker, permissionAuditLogger);

        Method method = Target.class.getMethod("methodWithoutPermission");
        RequirePermission annotation = method.getAnnotation(RequirePermission.class);

        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        // 无权限码时直接返回，不会调用 pjp.getSignature()
        MethodSignature methodSignature = mock(MethodSignature.class);

        assertDoesNotThrow(() -> aspect.checkPermission(pjp, annotation));
        verifyNoInteractions(tokenContextProvider, permissionChecker, permissionAuditLogger);
    }

    static class Target {
        @RequirePermission("user:create")
        public void methodWithPermission() {}

        @RequirePermission(value = {"user:read", "user:write"}, requireAll = true)
        public void methodWithRequireAll() {}

        @RequirePermission(value = "user:update", message = "自定义错误消息")
        public void methodWithMessage() {}

        @RequirePermission(value = {}, permissions = {})
        public void methodWithoutPermission() {}
    }

}
