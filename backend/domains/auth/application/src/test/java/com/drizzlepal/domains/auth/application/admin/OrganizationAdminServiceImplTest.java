package com.drizzlepal.domains.auth.application.admin;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.OrganizationAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.OrganizationTagAppService;
import com.drizzlepal.domains.auth.application.dto.CreateOrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateOrganizationAppDto;
import com.drizzlepal.domains.auth.domain.exception.OrganizationNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.OrganizationDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizationAdminServiceImplTest {

    private OrganizationRepositoryDomainRepository organizationRepository;

    private AuthorizationAppService authorizationService;

    private OrganizationAppServiceImpl service;

    @BeforeEach
    void setUp() {
        organizationRepository = mock(OrganizationRepositoryDomainRepository.class);
        authorizationService = mock(AuthorizationAppService.class);
        service = new OrganizationAppServiceImpl(organizationRepository, authorizationService, mock(DomainLogger.class),
                mock(com.drizzlepal.domains.auth.domain.port.TagQueryPortDomainPort.class),
                mock(OrganizationTagAppService.class));
    }

    @Test
    void createRejectsDuplicateName() {
        when(organizationRepository.existsByNameAndIdNot("技术部", null)).thenReturn(true);

        TestIo.input("name", "技术部");
        TestIo.output("exception", OrganizationNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(OrganizationNameDuplicateExceptionDomainException.class,
                () -> service.create(new CreateOrganizationAppDto("o1", "技术部", null, 1, null, List.of()), "admin-1"));
        verify(organizationRepository, never()).save(any(OrganizationDomainAggregate.class));
    }

    @Test
    void updateRejectsNameTakenByAnotherOrganization() {
        OrganizationDomainAggregate existing = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj("o1"),
                "产品部", null, 1, OrganizationStatusDomainEnum.ACTIVE, null);
        when(organizationRepository.findById(new OrganizationIdDomainValueObj("o1"))).thenReturn(Optional.of(existing));
        when(organizationRepository.existsByNameAndIdNot("技术部", new OrganizationIdDomainValueObj("o1")))
                .thenReturn(true);

        TestIo.input("organizationId", "o1");
        TestIo.input("name", "技术部");
        TestIo.output("exception", OrganizationNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(OrganizationNameDuplicateExceptionDomainException.class,
                () -> service.update(new UpdateOrganizationAppDto("o1", "技术部", null, 1, null, List.of()), "admin-1"));
    }

    @Test
    void updateAllowsKeepingOwnName() {
        OrganizationDomainAggregate existing = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj("o1"),
                "技术部", null, 1, OrganizationStatusDomainEnum.ACTIVE, null);
        when(organizationRepository.findById(new OrganizationIdDomainValueObj("o1"))).thenReturn(Optional.of(existing));
        when(organizationRepository.existsByNameAndIdNot("技术部", new OrganizationIdDomainValueObj("o1")))
                .thenReturn(false);
        when(organizationRepository.save(any(OrganizationDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdateOrganizationAppDto("o1", "技术部", null, 1, null, List.of()), "admin-1");

        TestIo.input("organizationId", "o1");
        TestIo.input("name", "技术部");
        TestIo.output("name", result.getName());
        assertEquals("技术部", result.getName());
    }

    @Test
    void activateTransitionsInactiveToActive() {
        OrganizationDomainAggregate existing = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj("o1"),
                "技术部", null, 1, OrganizationStatusDomainEnum.INACTIVE, null);
        when(organizationRepository.findById(new OrganizationIdDomainValueObj("o1"))).thenReturn(Optional.of(existing));
        when(organizationRepository.save(any(OrganizationDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.activate("o1", "admin-1");

        TestIo.input("organizationId", "o1");
        TestIo.input("targetStatus", "ACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(OrganizationStatusDomainEnum.ACTIVE, result.getStatus());
        verify(organizationRepository).save(any(OrganizationDomainAggregate.class));
    }

    @Test
    void deactivateTransitionsActiveToInactive() {
        OrganizationDomainAggregate existing = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj("o1"),
                "技术部", null, 1, OrganizationStatusDomainEnum.ACTIVE, null);
        when(organizationRepository.findById(new OrganizationIdDomainValueObj("o1"))).thenReturn(Optional.of(existing));
        when(organizationRepository.save(any(OrganizationDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.deactivate("o1", "admin-1");

        TestIo.input("organizationId", "o1");
        TestIo.input("targetStatus", "INACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(OrganizationStatusDomainEnum.INACTIVE, result.getStatus());
    }

    @Test
    void deactivateRejectsInactiveOrganization() {
        OrganizationDomainAggregate existing = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj("o2"),
                "产品部", null, 1, OrganizationStatusDomainEnum.INACTIVE, null);
        when(organizationRepository.findById(new OrganizationIdDomainValueObj("o2"))).thenReturn(Optional.of(existing));

        TestIo.input("organizationId", "o2");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.deactivate("o2", "admin-1"));
        verify(organizationRepository, never()).save(any(OrganizationDomainAggregate.class));
    }

    @Test
    void findTreeThrowsWhenNotGranted() {
        doThrow(new RuntimeException("denied")).when(authorizationService).ensureResourceGranted("admin-1",
                "api.admin.organizations.tree");

        TestIo.output("denied", true);
        assertThrows(RuntimeException.class, () -> service.findTree("admin-1"));
        verify(organizationRepository, never()).findAll();
    }

}
