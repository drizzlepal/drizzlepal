package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordDomainValueObjTest implements DomainValueObject {

    private final PasswordEncoderDomainPort encoder = mock(PasswordEncoderDomainPort.class);

    @Test
    void shouldReturnEncodedValue() {
        PasswordDomainValueObj password = new PasswordDomainValueObj("encoded-secret");
        TestIo.input("value", "encoded-secret");
        TestIo.output("password", password.getValue());
        assertEquals("encoded-secret", password.getValue());
    }

    @Test
    void shouldDelegateMatchesToEncoder() {
        PasswordDomainValueObj password = new PasswordDomainValueObj("encoded-secret");
        when(encoder.matches("plain", "encoded-secret")).thenReturn(true);
        TestIo.input("plainText", "plain");
        TestIo.input("encoded", "encoded-secret");
        boolean matches = password.matches("plain", encoder);
        TestIo.output("matches", matches);
        assertTrue(matches);
        verify(encoder).matches("plain", "encoded-secret");
    }

    @Test
    void shouldReturnFalseWhenPasswordDoesNotMatch() {
        PasswordDomainValueObj password = new PasswordDomainValueObj("encoded-secret");
        when(encoder.matches("wrong", "encoded-secret")).thenReturn(false);
        TestIo.input("plainText", "wrong");
        TestIo.input("encoded", "encoded-secret");
        boolean matches = password.matches("wrong", encoder);
        TestIo.output("matches", matches);
        assertFalse(matches);
    }

    @Test
    void shouldEncodePlainTextViaStaticFactory() {
        when(encoder.encode("plain-text")).thenReturn("encoded-value");
        PasswordDomainValueObj password = PasswordDomainValueObj.fromPlainText("plain-text", encoder);
        TestIo.input("plainText", "plain-text");
        TestIo.output("encoded", password.getValue());
        assertEquals("encoded-value", password.getValue());
        verify(encoder).encode("plain-text");
    }

}
