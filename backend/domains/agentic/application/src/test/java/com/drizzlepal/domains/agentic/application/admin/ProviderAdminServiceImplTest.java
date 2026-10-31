package com.drizzlepal.domains.agentic.application.admin;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.application.dto.CreateProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.ProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.UpdateProviderAppDto;
import com.drizzlepal.domains.agentic.application.port.AgenticAuthorizationAppPort;
import com.drizzlepal.domains.agentic.application.service.ProviderAppServiceImpl;
import com.drizzlepal.domains.agentic.domain.exception.ProviderNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.agentic.domain.exception.ProviderNotFoundExceptionDomainException;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** {@link ProviderAppServiceImpl} 应用服务单元测试（仓储/授权/日志全部 Mockito 替身）。 */
class ProviderAdminServiceImplTest {

    private static final String OPERATOR = "admin";

    private final ProviderRepositoryDomainRepository repository = mock(ProviderRepositoryDomainRepository.class);
    private final AgenticAuthorizationAppPort authorization = mock(AgenticAuthorizationAppPort.class);
    private final DomainLogger logger = mock(DomainLogger.class);

    private final ProviderAppServiceImpl service = new ProviderAppServiceImpl(repository, authorization, logger);

    private CreateProviderAppDto createCommand() {
        return new CreateProviderAppDto("OpenAI", "https://api.openai.com", "sk-enc", "gpt-4");
    }

    @Test
    void create_shouldSaveAndReturnResult() {
        when(repository.existsByNameAndIdNot("OpenAI", null)).thenReturn(false);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ProviderAppDto result = service.create(createCommand(), OPERATOR);

        TestIo.input("commandName", createCommand().getName());
        TestIo.output("resultName", result.getName());
        assertEquals("OpenAI", result.getName());
        assertNotNull(result.getId());
        assertTrue(result.getEnabled());
        verify(authorization).ensureResourceGranted(OPERATOR, "api.agentic.providers.create");
        verify(repository).save(any());
    }

    @Test
    void create_duplicateName_shouldThrow() {
        when(repository.existsByNameAndIdNot("OpenAI", null)).thenReturn(true);

        TestIo.input("commandName", "OpenAI");
        TestIo.output("exception", ProviderNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(ProviderNameDuplicateExceptionDomainException.class,
                () -> service.create(createCommand(), OPERATOR));
    }

    @Test
    void update_shouldApplyChanges() {
        UUID uuid = UUID.randomUUID();
        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(uuid);
        ProviderDomainAggregate existing = new ProviderDomainAggregate(id, "OpenAI", "https://old.url", "sk-old",
                "gpt-3.5", true);
        when(repository.findById(id)).thenReturn(Optional.of(existing));
        when(repository.existsByNameAndIdNot("OpenAI", id)).thenReturn(false);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateProviderAppDto cmd = new UpdateProviderAppDto(uuid.toString(), "OpenAI", "https://new.url", "sk-new",
                "gpt-4o");

        ProviderAppDto result = service.update(cmd, OPERATOR);

        TestIo.output("resultBaseUrl", result.getBaseUrl());
        TestIo.output("resultDefaultModel", result.getDefaultModel());
        assertEquals("https://new.url", result.getBaseUrl());
        assertEquals("gpt-4o", result.getDefaultModel());
        verify(repository).save(any());
    }

    @Test
    void update_notFound_shouldThrow() {
        UUID uuid = UUID.randomUUID();
        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(uuid);
        when(repository.findById(id)).thenReturn(Optional.empty());

        UpdateProviderAppDto cmd = new UpdateProviderAppDto(uuid.toString(), "OpenAI", "https://x", "k", "m");

        TestIo.output("exception", ProviderNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ProviderNotFoundExceptionDomainException.class, () -> service.update(cmd, OPERATOR));
    }

    @Test
    void findById_shouldReturnProvider() {
        UUID uuid = UUID.randomUUID();
        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(uuid);
        ProviderDomainAggregate existing = new ProviderDomainAggregate(id, "OpenAI", "https://api.openai.com", "sk-enc",
                "gpt-4", true);
        when(repository.findById(id)).thenReturn(Optional.of(existing));

        ProviderAppDto result = service.findById(uuid.toString(), OPERATOR);

        assertEquals("OpenAI", result.getName());
    }

    @Test
    void findById_notFound_shouldThrow() {
        UUID uuid = UUID.randomUUID();
        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(uuid);
        when(repository.findById(id)).thenReturn(Optional.empty());

        TestIo.output("exception", ProviderNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ProviderNotFoundExceptionDomainException.class, () -> service.findById(uuid.toString(), OPERATOR));
    }

    @Test
    void findAll_shouldReturnAllProviders() {
        ProviderDomainAggregate p1 = new ProviderDomainAggregate(ProviderIdDomainValueObj.newId(), "OpenAI",
                "https://openai.com", "k1", "gpt-4", true);
        ProviderDomainAggregate p2 = new ProviderDomainAggregate(ProviderIdDomainValueObj.newId(), "Azure",
                "https://azure.com", "k2", "gpt-4", false);
        when(repository.findAll()).thenReturn(List.of(p1, p2));

        List<ProviderAppDto> results = service.findAll(OPERATOR);

        TestIo.output("resultSize", results.size());
        assertEquals(2, results.size());
    }

    @Test
    void deleteById_shouldRemove() {
        UUID uuid = UUID.randomUUID();
        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(uuid);
        when(repository.findById(id))
                .thenReturn(Optional.of(new ProviderDomainAggregate(id, "OpenAI", "https://x", "k", "m", true)));

        service.deleteById(uuid.toString(), OPERATOR);

        verify(repository).deleteById(id);
    }

    @Test
    void deleteById_notFound_shouldThrow() {
        UUID uuid = UUID.randomUUID();
        ProviderIdDomainValueObj id = new ProviderIdDomainValueObj(uuid);
        when(repository.findById(id)).thenReturn(Optional.empty());

        TestIo.output("exception", ProviderNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ProviderNotFoundExceptionDomainException.class,
                () -> service.deleteById(uuid.toString(), OPERATOR));
    }
}
