package com.drizzlepal.domains.agentic.domain.model.aggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link Provider} 领域聚合单元测试。 */
class ProviderTest {

    @Test
    void create_shouldSetDefaultsAndMarkCreated() {
        Provider provider = Provider.create("OpenAI", "https://api.openai.com", "sk-enc", "gpt-4");

        assertNotNull(provider.getId());
        assertEquals("OpenAI", provider.getName());
        assertEquals("https://api.openai.com", provider.getBaseUrl());
        assertEquals("sk-enc", provider.getApiKeyEncrypted());
        assertEquals("gpt-4", provider.getDefaultModel());
        assertTrue(provider.isAvailable());
        assertEquals("system", provider.getCreatedBy());
        assertNull(provider.getDeletedBy());
    }

    @Test
    void update_shouldKeepEncryptedApiKeyWhenNull() {
        Provider provider = Provider.create("OpenAI", "https://api.openai.com", "sk-enc", "gpt-4");
        provider.update("OpenAI v2", "https://api.openai.com/v2", null, "gpt-4o");

        assertEquals("OpenAI v2", provider.getName());
        assertEquals("https://api.openai.com/v2", provider.getBaseUrl());
        assertEquals("sk-enc", provider.getApiKeyEncrypted());
        assertEquals("gpt-4o", provider.getDefaultModel());
        assertNotNull(provider.getUpdatedBy());
    }

    @Test
    void update_withNewApiKey_shouldReplace() {
        Provider provider = Provider.create("OpenAI", "https://api.openai.com", "sk-old", "gpt-4");
        provider.update("OpenAI", "https://api.openai.com", "sk-new", "gpt-4");

        assertEquals("sk-new", provider.getApiKeyEncrypted());
    }

    @Test
    void delete_shouldSoftDisable() {
        Provider provider = Provider.create("OpenAI", "https://api.openai.com", "sk-enc", "gpt-4");
        provider.delete();

        assertFalse(provider.isAvailable());
        assertNotNull(provider.getDeletedBy());
        assertNotNull(provider.getDeletedAt());
    }

    @Test
    void create_blankName_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () -> Provider.create("   ", "https://x", "k", "m"));
    }

    @Test
    void create_blankBaseUrl_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () -> Provider.create("OpenAI", "   ", "k", "m"));
    }

    @Test
    void isAvailable_falseWhenDisabled() {
        Provider provider = Provider.create("OpenAI", "https://x", "k", "m");
        provider.delete();
        assertFalse(provider.isAvailable());
    }
}
