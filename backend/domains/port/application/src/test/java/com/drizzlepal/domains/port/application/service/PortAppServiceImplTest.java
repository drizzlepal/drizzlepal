package com.drizzlepal.domains.port.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import com.drizzlepal.domains.common.application.port.TransactionPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.application.port.PortTypeRegistryAppPort;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;
import com.drizzlepal.domains.port.domain.port.PortDomainPort;
import com.drizzlepal.domains.port.domain.repository.PortRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PortAppServiceImplTest {

    @Test
    void shouldCreateAndUpdatePortInsideTransaction() {
        PortRepositoryDomainRepository repo = mock(PortRepositoryDomainRepository.class);
        PortTypeRegistryAppPort registry = mock(PortTypeRegistryAppPort.class);
        TransactionPort tx = mock(TransactionPort.class);
        PortAppServiceImpl service = new PortAppServiceImpl(repo, registry, tx);
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("p-1"), "名", "code", null, null, null, null);
        when(tx.execute(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>)inv.getArgument(0)).get());
        doAnswer(inv -> { ((Runnable)inv.getArgument(0)).run(); return null; }).when(tx).execute(any(Runnable.class));
        when(repo.page(any(), anyString(), any(), any(), any())).thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        when(repo.save(port)).thenReturn(port);
        TestIo.input("id", "p-1");
        TestIo.output("created", service.createPort(port).getId().getValue());
        assertEquals(port, service.createPort(port));
        assertEquals(port, service.updatePort(port));
    }

    @Test
    void shouldGetPortByIdAndDelete() {
        PortRepositoryDomainRepository repo = mock(PortRepositoryDomainRepository.class);
        PortTypeRegistryAppPort registry = mock(PortTypeRegistryAppPort.class);
        TransactionPort tx = mock(TransactionPort.class);
        PortAppServiceImpl service = new PortAppServiceImpl(repo, registry, tx);
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("p-1"), "名", "code", null, null, null, null);
        when(tx.execute(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>)inv.getArgument(0)).get());
        doAnswer(inv -> { ((Runnable)inv.getArgument(0)).run(); return null; }).when(tx).execute(any(Runnable.class));
        when(repo.page(any(), anyString(), any(), any(), any())).thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        when(repo.findById(any())).thenReturn(Optional.of(port));
        TestIo.input("id", "p-1");
        TestIo.output("found", service.getPortById("p-1").getId().getValue());
        service.deletePort("p-1");
        verify(repo).deleteById(any());
    }

    @Test
    void shouldPageAndListPorts() {
        PortRepositoryDomainRepository repo = mock(PortRepositoryDomainRepository.class);
        PortTypeRegistryAppPort registry = mock(PortTypeRegistryAppPort.class);
        TransactionPort tx = mock(TransactionPort.class);
        PortAppServiceImpl service = new PortAppServiceImpl(repo, registry, tx);
        when(tx.execute(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>)inv.getArgument(0)).get());
        doAnswer(inv -> { ((Runnable)inv.getArgument(0)).run(); return null; }).when(tx).execute(any(Runnable.class));
        when(repo.page(any(), anyString(), any(), any(), any())).thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        when(repo.findAll()).thenReturn(List.of());
        TestIo.input("keyword", "k");
        TestIo.output("allSize", service.getAllPorts().size());
        assertTrue(service.getAllPorts().isEmpty());
        assertEquals(0, service.pagePorts(mock(Pageable.class), "k", "INTERNAL", "CRYPTO", true).getRecords().size());
        assertEquals(0, service.getPortsByCategory("CRYPTO").size());
    }

    @Test
    void shouldInvokePortAndExistsByCode() {
        PortRepositoryDomainRepository repo = mock(PortRepositoryDomainRepository.class);
        PortTypeRegistryAppPort registry = mock(PortTypeRegistryAppPort.class);
        TransactionPort tx = mock(TransactionPort.class);
        PortAppServiceImpl service = new PortAppServiceImpl(repo, registry, tx);
        when(tx.execute(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>)inv.getArgument(0)).get());
        doAnswer(inv -> { ((Runnable)inv.getArgument(0)).run(); return null; }).when(tx).execute(any(Runnable.class));
        when(repo.page(any(), anyString(), any(), any(), any())).thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("p-1"), "名", "code", null, null, "{}", true);
        when(repo.findById(any())).thenReturn(Optional.of(port));
        PortDomainPort portBean = mock(PortDomainPort.class);
        when(portBean.getCode()).thenReturn("code");
        when(registry.findByCode("code")).thenReturn(Optional.of(portBean));
        when(portBean.execute(anyMap(), anyMap())).thenReturn(Map.of("ok", true));
        when(repo.existsByCode("code")).thenReturn(true);
        TestIo.input("id", "p-1");
        TestIo.output("invokeOk", service.invokePort("p-1", Map.of()).get("ok"));
        assertEquals(true, service.invokePort("p-1", Map.of()).get("ok"));
        assertTrue(service.existsByCode("code"));
    }

    @Test
    void shouldThrowWhenInvokeDisabledOrMissingPort() {
        PortRepositoryDomainRepository repo = mock(PortRepositoryDomainRepository.class);
        PortTypeRegistryAppPort registry = mock(PortTypeRegistryAppPort.class);
        TransactionPort tx = mock(TransactionPort.class);
        PortAppServiceImpl service = new PortAppServiceImpl(repo, registry, tx);
        when(tx.execute(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>)inv.getArgument(0)).get());
        doAnswer(inv -> { ((Runnable)inv.getArgument(0)).run(); return null; }).when(tx).execute(any(Runnable.class));
        when(repo.page(any(), anyString(), any(), any(), any())).thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        when(repo.findById(any())).thenReturn(Optional.empty());
        TestIo.input("id", "missing");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> service.invokePort("missing", Map.of()));
        PortDomainAggregate disabled = new PortDomainAggregate(
                new PortIdDomainValueObj("p-2"), "名", "code2", null, null, "{}", false);
        when(repo.findById(any())).thenReturn(Optional.of(disabled));
        TestIo.input("id", "p-2");
        TestIo.output("exception", IllegalStateException.class.getSimpleName());
        assertThrows(IllegalStateException.class, () -> service.invokePort("p-2", Map.of()));
    }

    @Test
    void shouldThrowWhenInvokePortImplementationMissing() {
        PortRepositoryDomainRepository repo = mock(PortRepositoryDomainRepository.class);
        PortTypeRegistryAppPort registry = mock(PortTypeRegistryAppPort.class);
        TransactionPort tx = mock(TransactionPort.class);
        PortAppServiceImpl service = new PortAppServiceImpl(repo, registry, tx);
        when(tx.execute(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>)inv.getArgument(0)).get());
        doAnswer(inv -> { ((Runnable)inv.getArgument(0)).run(); return null; }).when(tx).execute(any(Runnable.class));
        when(repo.page(any(), anyString(), any(), any(), any())).thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        PortDomainAggregate port = new PortDomainAggregate(
                new PortIdDomainValueObj("p-1"), "名", "code", null, null, "{}", true);
        when(repo.findById(any())).thenReturn(Optional.of(port));
        when(registry.findByCode("code")).thenReturn(Optional.empty());
        TestIo.input("code", "code");
        TestIo.output("exception", IllegalStateException.class.getSimpleName());
        assertThrows(IllegalStateException.class, () -> service.invokePort("p-1", Map.of()));
    }

    @Test
    void shouldPageWithNullTypeAndCategory() {
        PortRepositoryDomainRepository repo = mock(PortRepositoryDomainRepository.class);
        PortTypeRegistryAppPort registry = mock(PortTypeRegistryAppPort.class);
        TransactionPort tx = mock(TransactionPort.class);
        PortAppServiceImpl service = new PortAppServiceImpl(repo, registry, tx);
        when(tx.execute(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>)inv.getArgument(0)).get());
        doAnswer(inv -> { ((Runnable)inv.getArgument(0)).run(); return null; }).when(tx).execute(any(Runnable.class));
        when(repo.page(any(), any(), any(), any(), any())).thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        TestIo.input("type", "null");
        TestIo.input("category", "null");
        TestIo.output("records", service.pagePorts(mock(Pageable.class), null, null, null, true).getRecords().size());
        assertEquals(0, service.pagePorts(mock(Pageable.class), null, null, null, true).getRecords().size());
    }

}
