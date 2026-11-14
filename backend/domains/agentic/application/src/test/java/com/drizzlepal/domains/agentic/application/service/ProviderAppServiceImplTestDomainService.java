package com.drizzlepal.domains.agentic.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.drizzlepal.domains.agentic.application.dto.CreateProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.ProviderAppDto;
import com.drizzlepal.domains.agentic.application.dto.UpdateProviderAppDto;
import com.drizzlepal.domains.agentic.application.port.AgenticAuthorizationAppPort;
import com.drizzlepal.domains.agentic.domain.exception.ProviderNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.agentic.domain.exception.ProviderNotFoundExceptionDomainException;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ProviderDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.ProviderRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProviderAppServiceImplTestDomainService {

    @Test
    void shouldCreateAndUpdateAndFind() {
        ProviderRepositoryDomainRepository repo = mock(ProviderRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        ProviderAppServiceImpl service = new ProviderAppServiceImpl(repo, authz, logger);
        when(repo.existsByNameAndIdNot(anyString(), any())).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CreateProviderAppDto createCmd = new CreateProviderAppDto("OpenAI", "https://api.openai.com", "sk-xxx", "gpt-4");
        TestIo.input("operatorId", "admin");
        TestIo.output("name", service.create(createCmd, "admin").getName());
        assertEquals("OpenAI", service.create(createCmd, "admin").getName());
        ProviderDomainAggregate provider = new ProviderDomainAggregate(
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "OpenAI", "https://api.openai.com", "sk-xxx", "gpt-4", true);
        when(repo.findById(new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.of(provider));
        when(repo.existsByNameAndIdNot(anyString(), any())).thenReturn(false);
        when(repo.save(any())).thenReturn(provider);
        UpdateProviderAppDto updateCmd = new UpdateProviderAppDto("550e8400-e29b-41d4-a716-446655440000",
                "OpenAI-2", "https://api.openai.com", "sk-xxx", "gpt-4");
        ProviderAppDto updated = service.update(updateCmd, "admin");
        TestIo.output("name", updated.getName());
        assertEquals("OpenAI-2", updated.getName());
        ProviderAppDto found = service.findById("550e8400-e29b-41d4-a716-446655440000", "admin");
        TestIo.output("foundName", found.getName());
        assertEquals("OpenAI-2", found.getName());
    }

    @Test
    void shouldThrowWhenNotFoundOrNameDuplicate() {
        ProviderRepositoryDomainRepository repo = mock(ProviderRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        ProviderAppServiceImpl service = new ProviderAppServiceImpl(repo, authz, logger);
        when(repo.findById(new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.empty());
        TestIo.input("id", "550e8400-e29b-41d4-a716-446655440000");
        TestIo.output("exception", ProviderNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ProviderNotFoundExceptionDomainException.class,
                () -> service.findById("550e8400-e29b-41d4-a716-446655440000", "admin"));
        when(repo.existsByNameAndIdNot(anyString(), any())).thenReturn(true);
        CreateProviderAppDto createCmd = new CreateProviderAppDto("OpenAI", "https://api.openai.com", "sk-xxx", "gpt-4");
        TestIo.input("name", "OpenAI");
        TestIo.output("exception", ProviderNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(ProviderNameDuplicateExceptionDomainException.class, () -> service.create(createCmd, "admin"));
    }

    @Test
    void shouldFindAllAndPageAndDelete() {
        ProviderRepositoryDomainRepository repo = mock(ProviderRepositoryDomainRepository.class);
        AgenticAuthorizationAppPort authz = mock(AgenticAuthorizationAppPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        ProviderAppServiceImpl service = new ProviderAppServiceImpl(repo, authz, logger);
        ProviderDomainAggregate provider = new ProviderDomainAggregate(
                new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")),
                "OpenAI", "https://api.openai.com", "sk-xxx", "gpt-4", true);
        when(repo.findAll()).thenReturn(List.of(provider));
        TestIo.input("operatorId", "admin");
        TestIo.output("allSize", service.findAll("admin").size());
        assertEquals(1, service.findAll("admin").size());
        Pageable pageable = new Pageable(1, 10);
        when(repo.findAll()).thenReturn(List.of(provider));
        TestIo.output("pageTotal", service.page(pageable, null, "admin").getTotal());
        assertEquals(1, service.page(pageable, null, "admin").getTotal());
        when(repo.findById(new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))))
                .thenReturn(Optional.of(provider));
        service.deleteById("550e8400-e29b-41d4-a716-446655440000", "admin");
        verify(repo).deleteById(new ProviderIdDomainValueObj(UUID.fromString("550e8400-e29b-41d4-a716-446655440000")));
    }

}
