package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordTest {

    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    @Test
    void shouldReturnEncodedValue() {
        Password password = new Password("encoded-secret");
        TestIo.input("value", "encoded-secret");
        TestIo.output("password", password.getValue());
        assertEquals("encoded-secret", password.getValue());
    }

    @Test
    void shouldDelegateMatchesToEncoder() {
        Password password = new Password("encoded-secret");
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
        Password password = new Password("encoded-secret");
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
        Password password = Password.fromPlainText("plain-text", encoder);
        TestIo.input("plainText", "plain-text");
        TestIo.output("encoded", password.getValue());
        assertEquals("encoded-value", password.getValue());
        verify(encoder).encode("plain-text");
    }

}
