package com.drizzlepal.commons.ai.model;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ProviderTypeTest {

    @Test
    void fromCodeShouldReturnOpenai() {
        TestIo.input("code", "openai");
        TestIo.output("type", ProviderType.fromCode("openai"));
        assertEquals(ProviderType.OPENAI, ProviderType.fromCode("openai"));
    }

    @Test
    void fromCodeShouldReturnAnthropic() {
        TestIo.input("code", "anthropic");
        TestIo.output("type", ProviderType.fromCode("anthropic"));
        assertEquals(ProviderType.ANTHROPIC, ProviderType.fromCode("anthropic"));
    }

    @Test
    void fromCodeShouldReturnGoogle() {
        TestIo.input("code", "google");
        TestIo.output("type", ProviderType.fromCode("google"));
        assertEquals(ProviderType.GOOGLE, ProviderType.fromCode("google"));
    }

    @Test
    void fromCodeShouldReturnNullForUnknown() {
        TestIo.input("code", "unknown");
        TestIo.output("type", ProviderType.fromCode("unknown"));
        assertNull(ProviderType.fromCode("unknown"));
    }

    @Test
    void fromCodeShouldReturnNullForNull() {
        TestIo.input("code", (Object) null);
        TestIo.output("type", ProviderType.fromCode(null));
        assertNull(ProviderType.fromCode(null));
    }

    @Test
    void fromCodeShouldBeCaseInsensitive() {
        TestIo.input("code", "OPENAI");
        TestIo.output("type", ProviderType.fromCode("OPENAI"));
        assertEquals(ProviderType.OPENAI, ProviderType.fromCode("OPENAI"));
    }

    @Test
    void getCodeShouldReturnOpenaiCode() {
        TestIo.output("code", ProviderType.OPENAI.getCode());
        assertEquals("openai", ProviderType.OPENAI.getCode());
    }

    @Test
    void getCodeShouldReturnAnthropicCode() {
        TestIo.output("code", ProviderType.ANTHROPIC.getCode());
        assertEquals("anthropic", ProviderType.ANTHROPIC.getCode());
    }

    @Test
    void getCodeShouldReturnGoogleCode() {
        TestIo.output("code", ProviderType.GOOGLE.getCode());
        assertEquals("google", ProviderType.GOOGLE.getCode());
    }

}
