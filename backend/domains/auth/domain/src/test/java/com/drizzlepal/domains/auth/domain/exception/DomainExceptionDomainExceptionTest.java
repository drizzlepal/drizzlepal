package com.drizzlepal.domains.auth.domain.exception;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;

import static org.junit.jupiter.api.Assertions.*;

class DomainExceptionDomainExceptionTest extends DomainException {

    DomainExceptionDomainExceptionTest() {
        super("test");
    }

    @Test
    void shouldDeriveErrorCodeFromAuthenticationFailedException() {
        DomainException ex = new AuthenticationFailedExceptionDomainException("auth failed");
        TestIo.input("message", "auth failed");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("AuthenticationFailed", ex.getErrorCode());
        assertEquals("auth failed", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromInactiveUserException() {
        DomainException ex = new InactiveUserExceptionDomainException("user inactive");
        TestIo.input("message", "user inactive");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InactiveUser", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidPasswordException() {
        DomainException ex = new InvalidPasswordExceptionDomainException("bad password");
        TestIo.input("message", "bad password");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InvalidPassword", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidRefreshTokenException() {
        DomainException ex = new InvalidRefreshTokenExceptionDomainException("bad token");
        TestIo.input("message", "bad token");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InvalidRefreshToken", ex.getErrorCode());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidSessionException() {
        DomainException ex = new InvalidSessionExceptionDomainException("bad session");
        TestIo.input("message", "bad session");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InvalidSession", ex.getErrorCode());
    }

    @Test
    void shouldBeRuntimeException() {
        DomainException ex = new AuthenticationFailedExceptionDomainException("msg");
        TestIo.input("message", "msg");
        TestIo.output("isRuntimeException", ex instanceof RuntimeException);
        assertInstanceOf(RuntimeException.class, ex);
    }

    @Test
    void shouldDeriveErrorCodeFromUsernameDuplicateException() {
        DomainException ex = new UsernameDuplicateExceptionDomainException("admin");
        TestIo.input("username", "admin");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("UsernameDuplicate", ex.getErrorCode());
        assertEquals("用户名已存在: admin", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromSettingCodeDuplicateException() {
        DomainException ex = new SettingCodeDuplicateExceptionDomainException("theme.color");
        TestIo.input("code", "theme.color");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("SettingCodeDuplicate", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("theme.color"));
    }

    @Test
    void shouldDeriveErrorCodeFromRoleNameDuplicateException() {
        DomainException ex = new RoleNameDuplicateExceptionDomainException("管理员");
        TestIo.input("name", "管理员");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("RoleNameDuplicate", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("管理员"));
    }

    @Test
    void shouldDeriveErrorCodeFromPermissionNameDuplicateException() {
        DomainException ex = new PermissionNameDuplicateExceptionDomainException("用户管理");
        TestIo.input("name", "用户管理");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("PermissionNameDuplicate", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("用户管理"));
    }

    @Test
    void shouldDeriveErrorCodeFromOrganizationNameDuplicateException() {
        DomainException ex = new OrganizationNameDuplicateExceptionDomainException("总部");
        TestIo.input("name", "总部");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("OrganizationNameDuplicate", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("总部"));
    }

    @Test
    void shouldDeriveErrorCodeFromOrganizationTagNotFoundException() {
        DomainException ex = new OrganizationTagNotFoundExceptionDomainException("tag-1");
        TestIo.input("tagId", "tag-1");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("OrganizationTagNotFound", ex.getErrorCode());
        assertEquals("组织引用的标签不存在: tag-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromOrganizationTagValidationException() {
        DomainException ex = new OrganizationTagValidationExceptionDomainException("cat-1");
        TestIo.input("categoryId", "cat-1");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("OrganizationTagValidation", ex.getErrorCode());
        assertTrue(ex.getMessage().contains("cat-1"));
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidDataScopeException() {
        DomainException ex = new InvalidDataScopeExceptionDomainException("策略类型 ALL 不允许配置 scopeValues");
        TestIo.input("message", "策略类型 ALL 不允许配置 scopeValues");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("InvalidDataScope", ex.getErrorCode());
        assertEquals("策略类型 ALL 不允许配置 scopeValues", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromBuiltInEntityProtectedException() {
        DomainException ex = new BuiltInEntityProtectedExceptionDomainException("资源", "builtin-1");
        TestIo.input("entity", "资源");
        TestIo.input("id", "builtin-1");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("BuiltInEntityProtected", ex.getErrorCode());
        assertEquals("系统内置资源 (builtin-1) 不允许删除，主键不可变", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromAccountLockedException() {
        DomainException ex = new AccountLockedExceptionDomainException("账号已锁定，请稍后再试");
        TestIo.input("message", "账号已锁定，请稍后再试");
        TestIo.output("errorCode", ex.getErrorCode());
        assertEquals("AccountLocked", ex.getErrorCode());
        assertEquals("账号已锁定，请稍后再试", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromSettingNotFoundException() {
        SettingNotFoundExceptionDomainException ex = new SettingNotFoundExceptionDomainException("theme.color");
        TestIo.input("key", "theme.color");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("SettingNotFound", ex.getErrorCode());
        assertEquals("设置项未找到: theme.color", ex.getMessage());
    }

    @Test
    void shouldSupportCauseConstructorForSettingNotFoundException() {
        SettingNotFoundExceptionDomainException ex = new SettingNotFoundExceptionDomainException("加载失败",
                new IllegalStateException("root"));
        TestIo.input("message", "加载失败");
        TestIo.output("causeMessage", ex.getCause().getMessage());
        assertEquals("SettingNotFound", ex.getErrorCode());
        assertEquals("加载失败", ex.getMessage());
        assertEquals("root", ex.getCause().getMessage());
    }

}
