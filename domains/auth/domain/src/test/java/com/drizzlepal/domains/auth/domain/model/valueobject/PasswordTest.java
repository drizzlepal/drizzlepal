package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordTest {

    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    @Test
    void shouldReturnEncodedValue() {
        Password password = new Password("encoded-secret");
        assertEquals("encoded-secret", password.getValue());
    }

    @Test
    void shouldDelegateMatchesToEncoder() {
        Password password = new Password("encoded-secret");
        when(encoder.matches("plain", "encoded-secret")).thenReturn(true);
        assertTrue(password.matches("plain", encoder));
        verify(encoder).matches("plain", "encoded-secret");
    }

    @Test
    void shouldReturnFalseWhenPasswordDoesNotMatch() {
        Password password = new Password("encoded-secret");
        when(encoder.matches("wrong", "encoded-secret")).thenReturn(false);
        assertFalse(password.matches("wrong", encoder));
    }

    @Test
    void shouldEncodePlainTextViaStaticFactory() {
        when(encoder.encode("plain-text")).thenReturn("encoded-value");
        Password password = Password.fromPlainText("plain-text", encoder);
        assertEquals("encoded-value", password.getValue());
        verify(encoder).encode("plain-text");
    }

}
