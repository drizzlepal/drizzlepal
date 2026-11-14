package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ProviderInfraDataObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.ProviderInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 提供商仓储实现测试。 */
class ProviderInfraRepositoryTest {

    @Test
    void save_shouldInsertNewProvider() {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(mapper.selectById(eq("11111111-1111-1111-1111-111111111111"))).thenReturn(null);

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, tokenContextProvider);

        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));
        ProviderDomainAggregate provider = new ProviderDomainAggregate(id, "OpenAI", "https://api.openai.com",
                "sk-encrypted", "gpt-4", true);
        provider.markCreated("user-1");

        TestIo.input("providerName", "OpenAI");
        TestIo.input("operatorId", "user-1");

        ProviderDomainAggregate result = repo.save(provider);

        TestIo.output("resultId", result.getId().getValue().toString());
        TestIo.output("resultName", result.getName());

        assertNotNull(result);
        assertEquals("OpenAI", result.getName());
        verify(mapper).insert(any(ProviderInfraDataObj.class));
    }

    @Test
    void findById_whenExists_shouldReturnDomainAggregate() {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        ProviderInfraDataObj doObj = new ProviderInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setName("OpenAI");
        doObj.setBaseUrl("https://api.openai.com");
        doObj.setApiKeyEncrypted("sk-enc");
        doObj.setDefaultModel("gpt-4");
        doObj.setEnabled(true);
        doObj.setDeleted(false);
        when(mapper.selectById(eq("11111111-1111-1111-1111-111111111111"))).thenReturn(doObj);

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, mock(TokenContextProvider.class));

        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));

        TestIo.input("providerId", id.getValue().toString());

        Optional<ProviderDomainAggregate> result = repo.findById(id);

        TestIo.output("found", result.isPresent());

        assertTrue(result.isPresent());
        assertEquals("OpenAI", result.get().getName());
        assertEquals("https://api.openai.com", result.get().getBaseUrl());
    }

    @Test
    void findById_whenNotExists_shouldReturnEmpty() {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        when(mapper.selectById(eq("99999999-9999-9999-9999-999999999999"))).thenReturn(null);

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, mock(TokenContextProvider.class));

        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(
                UUID.fromString("99999999-9999-9999-9999-999999999999"));

        TestIo.input("providerId", id.getValue().toString());

        Optional<ProviderDomainAggregate> result = repo.findById(id);

        TestIo.output("found", result.isPresent());

        assertFalse(result.isPresent());
    }

    @Test
    void findAll_shouldReturnNonDeletedProviders() {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        ProviderInfraDataObj doObj1 = new ProviderInfraDataObj();
        doObj1.setId("11111111-1111-1111-1111-111111111111");
        doObj1.setName("OpenAI");
        doObj1.setBaseUrl("https://api.openai.com");
        doObj1.setDeleted(false);
        ProviderInfraDataObj doObj2 = new ProviderInfraDataObj();
        doObj2.setId("22222222-2222-2222-2222-222222222222");
        doObj2.setName("Anthropic");
        doObj2.setBaseUrl("https://api.anthropic.com");
        doObj2.setDeleted(false);
        when(mapper.selectList(any())).thenReturn(java.util.List.of(doObj1, doObj2));

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, mock(TokenContextProvider.class));

        TestIo.input("operatorId", "user-1");

        java.util.List<ProviderDomainAggregate> results = repo.findAll();

        TestIo.output("resultCount", results.size());

        assertEquals(2, results.size());
        assertEquals("OpenAI", results.get(0).getName());
        assertEquals("Anthropic", results.get(1).getName());
    }

    @Test
    void findByEnabled_shouldReturnProvidersByEnabledFlag() {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        ProviderInfraDataObj doObj = new ProviderInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setName("OpenAI");
        doObj.setBaseUrl("https://api.openai.com");
        doObj.setDeleted(false);
        when(mapper.selectList(any())).thenReturn(java.util.List.of(doObj));

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, mock(TokenContextProvider.class));

        TestIo.input("enabled", true);

        java.util.List<ProviderDomainAggregate> results = repo.findByEnabled(true);

        TestIo.output("resultCount", results.size());

        assertEquals(1, results.size());
        assertEquals("OpenAI", results.get(0).getName());
    }

    @Test
    void existsByNameAndIdNot_whenDuplicateExists_shouldReturnTrue() {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        when(mapper.selectCount(any())).thenReturn(1L);

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, mock(TokenContextProvider.class));

        TestIo.input("name", "OpenAI");
        TestIo.input("excludeId", "null");

        boolean exists = repo.existsByNameAndIdNot("OpenAI", null);

        TestIo.output("exists", exists);

        assertTrue(exists);
    }

    @Test
    void existsByNameAndIdNot_whenNoDuplicate_shouldReturnFalse() {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        when(mapper.selectCount(any())).thenReturn(0L);

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, mock(TokenContextProvider.class));

        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));

        TestIo.input("name", "OpenAI");
        TestIo.input("excludeId", id.getValue().toString());

        boolean exists = repo.existsByNameAndIdNot("OpenAI", id);

        TestIo.output("exists", exists);

        assertFalse(exists);
    }

    @Test
    void deleteById_whenExists_shouldSoftDelete() {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        ProviderInfraDataObj doObj = new ProviderInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setName("OpenAI");
        doObj.setBaseUrl("https://api.openai.com");
        doObj.setDeleted(false);
        when(mapper.selectById(eq("11111111-1111-1111-1111-111111111111"))).thenReturn(doObj);

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, tokenContextProvider);

        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));

        TestIo.input("providerId", id.getValue().toString());
        TestIo.input("operatorId", "user-1");

        repo.deleteById(id);

        TestIo.output("deleted", true);

        verify(mapper).updateById(any(ProviderInfraDataObj.class));
    }

    @Test
    void beforeCreate_shouldSetAuditFields() throws Exception {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, tokenContextProvider);

        ProviderInfraDataObj current = new ProviderInfraDataObj();
        current.setId("11111111-1111-1111-1111-111111111111");
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);

        TestIo.input("operatorId", "user-1");

        java.lang.reflect.Method method = ProviderInfraRepository.class.getDeclaredMethod("beforeCreate",
                ProviderInfraDataObj.class, LocalDateTime.class);
        method.setAccessible(true);
        method.invoke(repo, current, now);

        TestIo.output("createdBy", current.getCreatedBy());
        TestIo.output("updatedBy", current.getUpdatedBy());

        assertEquals("user-1", current.getCreatedBy());
        assertEquals("user-1", current.getUpdatedBy());
    }

    @Test
    void beforeUpdate_shouldPreserveCreatedByAndSetUpdatedBy() throws Exception {
        ProviderInfraMapper mapper = mock(ProviderInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-2"));

        ProviderInfraRepository repo = new ProviderInfraRepository(mapper, tokenContextProvider);

        ProviderInfraDataObj existed = new ProviderInfraDataObj();
        existed.setCreatedBy("user-1");
        existed.setDeletedBy("user-1");
        existed.setDeletedAt(LocalDateTime.of(2026, 8, 11, 0, 0));
        ProviderInfraDataObj current = new ProviderInfraDataObj();
        current.setId("11111111-1111-1111-1111-111111111111");
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);

        TestIo.input("operatorId", "user-2");

        java.lang.reflect.Method method = ProviderInfraRepository.class.getDeclaredMethod("beforeUpdate",
                ProviderInfraDataObj.class, ProviderInfraDataObj.class, LocalDateTime.class);
        method.setAccessible(true);
        method.invoke(repo, existed, current, now);

        TestIo.output("createdBy", current.getCreatedBy());
        TestIo.output("updatedBy", current.getUpdatedBy());

        assertEquals("user-1", current.getCreatedBy());
        assertEquals("user-2", current.getUpdatedBy());
    }
}
