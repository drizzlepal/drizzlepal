package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import java.util.Set;

import com.drizzlepal.domains.auth.domain.exception.InvalidPasswordExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.enums.UserStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.PasswordDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.RoleIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserDomainAggregateTest implements DomainAggregate {

    private final PasswordEncoderDomainPort encoder = mock(PasswordEncoderDomainPort.class);

    private PasswordDomainValueObj password;

    private UserDomainAggregate user;

    @BeforeEach
    void setUp() {
        password = new PasswordDomainValueObj("encoded-password");
        UserIdDomainValueObj userId = new UserIdDomainValueObj("user-1");
        Set<RoleIdDomainValueObj> roles = Set.of(new RoleIdDomainValueObj("role-1"),
                new RoleIdDomainValueObj("role-2"));
        user = new UserDomainAggregate(userId, "testuser", password, "test@example.com", "13800138000", roles,
                UserStatusDomainEnum.ACTIVE);
    }

    @Test
    void shouldReturnCorrectGetters() {
        TestIo.input("username", "testuser");
        TestIo.output("id", user.getId().getValue());
        TestIo.output("username", user.getUsername());
        TestIo.output("email", user.getEmail());
        TestIo.output("mobile", user.getMobile());
        TestIo.output("roleCount", user.getRoleIds().size());
        TestIo.output("status", user.getStatus());
        assertEquals(new UserIdDomainValueObj("user-1"), user.getId());
        assertEquals("testuser", user.getUsername());
        assertEquals(password, user.getPassword());
        assertEquals("test@example.com", user.getEmail());
        assertEquals("13800138000", user.getMobile());
        assertEquals(Set.of(new RoleIdDomainValueObj("role-1"), new RoleIdDomainValueObj("role-2")), user.getRoleIds());
        assertEquals(UserStatusDomainEnum.ACTIVE, user.getStatus());
    }

    @Test
    void shouldVerifyCorrectPassword() {
        when(encoder.matches("correct-password", "encoded-password")).thenReturn(true);
        TestIo.input("rawPassword", "correct-password");
        TestIo.output("verified", user.verifyPassword("correct-password", encoder));
        assertTrue(user.verifyPassword("correct-password", encoder));
    }

    @Test
    void shouldRejectIncorrectPassword() {
        when(encoder.matches("wrong-password", "encoded-password")).thenReturn(false);
        TestIo.input("rawPassword", "wrong-password");
        TestIo.output("verified", user.verifyPassword("wrong-password", encoder));
        assertFalse(user.verifyPassword("wrong-password", encoder));
    }

    @Test
    void shouldChangePasswordWhenOldPasswordIsCorrect() {
        when(encoder.matches("old-password", "encoded-password")).thenReturn(true);
        when(encoder.encode("new-password")).thenReturn("encoded-new-password");
        user.changePassword("old-password", "new-password", encoder);
        TestIo.input("oldPassword", "old-password");
        TestIo.input("newPassword", "new-password");
        TestIo.output("encoded", user.getPassword().getValue());
        assertEquals("encoded-new-password", user.getPassword().getValue());
        verify(encoder).matches("old-password", "encoded-password");
        verify(encoder).encode("new-password");
    }

    @Test
    void shouldThrowWhenChangePasswordWithWrongOldPassword() {
        when(encoder.matches("wrong-old", "encoded-password")).thenReturn(false);
        InvalidPasswordExceptionDomainException ex = assertThrows(InvalidPasswordExceptionDomainException.class,
                () -> user.changePassword("wrong-old", "new-password", encoder));
        TestIo.input("oldPassword", "wrong-old");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("原密码不正确", ex.getMessage());
    }

}
