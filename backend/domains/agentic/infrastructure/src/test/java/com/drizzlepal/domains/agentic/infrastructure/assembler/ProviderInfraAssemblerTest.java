package com.drizzlepal.domains.agentic.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ProviderInfraDataObj;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 提供商基础设施组装器测试。 */
class ProviderInfraAssemblerTest {

    @Test
    void toDO_shouldConvertDomainAggregateToDataObj() {
        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(UUID.fromString("11111111-1111-1111-1111-111111111111"));
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        ProviderDomainAggregate provider = new ProviderDomainAggregate(id, "OpenAI", "https://api.openai.com",
                "sk-encrypted", "gpt-4", true);
        provider.markCreated("user-1");
        provider.markUpdated("user-1");

        TestIo.input("providerId", id.getValue().toString());
        TestIo.input("providerName", "OpenAI");

        ProviderInfraDataObj doObj = ProviderInfraAssembler.toDO(provider);

        TestIo.output("doId", doObj.getId());
        TestIo.output("doName", doObj.getName());

        assertNotNull(doObj);
        assertEquals("11111111-1111-1111-1111-111111111111", doObj.getId());
        assertEquals("OpenAI", doObj.getName());
        assertEquals("https://api.openai.com", doObj.getBaseUrl());
        assertEquals("sk-encrypted", doObj.getApiKeyEncrypted());
        assertEquals("gpt-4", doObj.getDefaultModel());
        assertTrue(doObj.getEnabled());
        assertEquals("user-1", doObj.getCreatedBy());
        assertNotNull(doObj.getCreatedAt());
        assertEquals("user-1", doObj.getUpdatedBy());
        assertNotNull(doObj.getUpdatedAt());
        assertFalse(doObj.getDeleted());
    }

    @Test
    void toDomain_shouldConvertDataObjToDomainAggregate() {
        ProviderInfraDataObj doObj = new ProviderInfraDataObj();
        doObj.setId("22222222-2222-2222-2222-222222222222");
        doObj.setName("Anthropic");
        doObj.setBaseUrl("https://api.anthropic.com");
        doObj.setApiKeyEncrypted("sk-enc");
        doObj.setDefaultModel("claude-4");
        doObj.setEnabled(false);
        doObj.setCreatedBy("user-2");
        doObj.setCreatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        doObj.setUpdatedBy("user-2");
        doObj.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));
        doObj.setDeletedBy("user-2");
        doObj.setDeletedAt(LocalDateTime.of(2026, 8, 13, 11, 0));
        doObj.setDeleted(true);

        TestIo.input("doId", doObj.getId());
        TestIo.input("doDeleted", doObj.getDeleted());

        ProviderDomainAggregate provider = ProviderInfraAssembler.toDomain(doObj);

        TestIo.output("domainId", provider.getId().getValue().toString());
        TestIo.output("domainDeleted", provider.isDeleted());

        assertNotNull(provider);
        assertEquals("22222222-2222-2222-2222-222222222222", provider.getId().getValue().toString());
        assertEquals("Anthropic", provider.getName());
        assertEquals("https://api.anthropic.com", provider.getBaseUrl());
        assertEquals("sk-enc", provider.getApiKeyEncrypted());
        assertEquals("claude-4", provider.getDefaultModel());
        assertFalse(provider.getEnabled());
        assertEquals("user-2", provider.getCreatedBy());
        assertEquals("user-2", provider.getUpdatedBy());
        assertTrue(provider.isDeleted());
    }
}
