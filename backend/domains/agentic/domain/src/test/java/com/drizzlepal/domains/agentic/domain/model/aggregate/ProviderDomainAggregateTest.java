package com.drizzlepal.domains.agentic.domain.model.aggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link ProviderDomainAggregate} 领域聚合单元测试。 */
class ProviderDomainAggregateTest {

    @Test
    void create_shouldSetDefaultsAndMarkCreated() {
        ProviderDomainAggregate provider = ProviderDomainAggregate.create("OpenAI", "https://api.openai.com", "sk-enc",
                "gpt-4");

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
        ProviderDomainAggregate provider = ProviderDomainAggregate.create("OpenAI", "https://api.openai.com", "sk-enc",
                "gpt-4");
        provider.update("OpenAI v2", "https://api.openai.com/v2", null, "gpt-4o");

        assertEquals("OpenAI v2", provider.getName());
        assertEquals("https://api.openai.com/v2", provider.getBaseUrl());
        assertEquals("sk-enc", provider.getApiKeyEncrypted());
        assertEquals("gpt-4o", provider.getDefaultModel());
        assertNotNull(provider.getUpdatedBy());
    }

    @Test
    void update_withNewApiKey_shouldReplace() {
        ProviderDomainAggregate provider = ProviderDomainAggregate.create("OpenAI", "https://api.openai.com", "sk-old",
                "gpt-4");
        provider.update("OpenAI", "https://api.openai.com", "sk-new", "gpt-4");

        assertEquals("sk-new", provider.getApiKeyEncrypted());
    }

    @Test
    void delete_shouldSoftDisable() {
        ProviderDomainAggregate provider = ProviderDomainAggregate.create("OpenAI", "https://api.openai.com", "sk-enc",
                "gpt-4");
        provider.delete();

        assertFalse(provider.isAvailable());
        assertNotNull(provider.getDeletedBy());
        assertNotNull(provider.getDeletedAt());
    }

    @Test
    void create_blankName_shouldThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> ProviderDomainAggregate.create("   ", "https://x", "k", "m"));
    }

    @Test
    void create_blankBaseUrl_shouldThrow() {
        assertThrows(IllegalArgumentException.class, () -> ProviderDomainAggregate.create("OpenAI", "   ", "k", "m"));
    }

    @Test
    void isAvailable_falseWhenDisabled() {
        ProviderDomainAggregate provider = ProviderDomainAggregate.create("OpenAI", "https://x", "k", "m");
        provider.delete();
        assertFalse(provider.isAvailable());
    }

    @Test
    void fullConstructor_shouldDefaultEnabledTrueWhenNull() {
        // enabled 传 null → 默认 true；显式 false → 不可用
        ProviderDomainAggregate defaultEnabled = new ProviderDomainAggregate(ProviderIdDomainValueObj.newId(), "A",
                "https://a", "k", "m", null);
        assertTrue(defaultEnabled.isAvailable());
        ProviderDomainAggregate explicitDisabled = new ProviderDomainAggregate(ProviderIdDomainValueObj.newId(), "A",
                "https://a", "k", "m", false);
        assertFalse(explicitDisabled.isAvailable());
    }
}
