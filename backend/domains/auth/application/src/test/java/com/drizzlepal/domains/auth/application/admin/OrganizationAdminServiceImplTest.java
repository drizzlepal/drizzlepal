package com.drizzlepal.domains.auth.application.admin;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.admin.command.CreateOrganizationCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateOrganizationCommand;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.query.OrganizationQuery;
import com.drizzlepal.domains.auth.application.service.OrganizationTagValidator;
import com.drizzlepal.domains.auth.domain.exception.OrganizationNameDuplicateException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Organization;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatus;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationId;
import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrganizationAdminServiceImplTest {

    private OrganizationRepository organizationRepository;

    private AuthorizationService authorizationService;

    private OrganizationAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        organizationRepository = mock(OrganizationRepository.class);
        authorizationService = mock(AuthorizationService.class);
        service = new OrganizationAdminServiceImpl(organizationRepository, mock(OrganizationQuery.class),
                authorizationService, mock(DomainLogger.class),
                mock(com.drizzlepal.domains.auth.domain.port.TagQueryPort.class), mock(OrganizationTagValidator.class));
    }

    @Test
    void createRejectsDuplicateName() {
        when(organizationRepository.existsByNameAndIdNot("技术部", null)).thenReturn(true);

        TestIo.input("name", "技术部");
        TestIo.output("exception", OrganizationNameDuplicateException.class.getSimpleName());
        assertThrows(OrganizationNameDuplicateException.class,
                () -> service.create(new CreateOrganizationCommand("o1", "技术部", null, 1, null, List.of()), "admin-1"));
        verify(organizationRepository, never()).save(any(Organization.class));
    }

    @Test
    void updateRejectsNameTakenByAnotherOrganization() {
        Organization existing = new Organization(new OrganizationId("o1"), "产品部", null, 1, OrganizationStatus.ACTIVE,
                null);
        when(organizationRepository.findById(new OrganizationId("o1"))).thenReturn(Optional.of(existing));
        when(organizationRepository.existsByNameAndIdNot("技术部", new OrganizationId("o1"))).thenReturn(true);

        TestIo.input("organizationId", "o1");
        TestIo.input("name", "技术部");
        TestIo.output("exception", OrganizationNameDuplicateException.class.getSimpleName());
        assertThrows(OrganizationNameDuplicateException.class,
                () -> service.update(new UpdateOrganizationCommand("o1", "技术部", null, 1, null, List.of()), "admin-1"));
    }

    @Test
    void updateAllowsKeepingOwnName() {
        Organization existing = new Organization(new OrganizationId("o1"), "技术部", null, 1, OrganizationStatus.ACTIVE,
                null);
        when(organizationRepository.findById(new OrganizationId("o1"))).thenReturn(Optional.of(existing));
        when(organizationRepository.existsByNameAndIdNot("技术部", new OrganizationId("o1"))).thenReturn(false);
        when(organizationRepository.save(any(Organization.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdateOrganizationCommand("o1", "技术部", null, 1, null, List.of()), "admin-1");

        TestIo.input("organizationId", "o1");
        TestIo.input("name", "技术部");
        TestIo.output("name", result.getName());
        assertEquals("技术部", result.getName());
    }

    @Test
    void activateTransitionsInactiveToActive() {
        Organization existing = new Organization(new OrganizationId("o1"), "技术部", null, 1, OrganizationStatus.INACTIVE,
                null);
        when(organizationRepository.findById(new OrganizationId("o1"))).thenReturn(Optional.of(existing));
        when(organizationRepository.save(any(Organization.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.activate("o1", "admin-1");

        TestIo.input("organizationId", "o1");
        TestIo.input("targetStatus", "ACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(OrganizationStatus.ACTIVE, result.getStatus());
        verify(organizationRepository).save(any(Organization.class));
    }

    @Test
    void deactivateTransitionsActiveToInactive() {
        Organization existing = new Organization(new OrganizationId("o1"), "技术部", null, 1, OrganizationStatus.ACTIVE,
                null);
        when(organizationRepository.findById(new OrganizationId("o1"))).thenReturn(Optional.of(existing));
        when(organizationRepository.save(any(Organization.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.deactivate("o1", "admin-1");

        TestIo.input("organizationId", "o1");
        TestIo.input("targetStatus", "INACTIVE");
        TestIo.output("status", result.getStatus());
        assertEquals(OrganizationStatus.INACTIVE, result.getStatus());
    }

    @Test
    void deactivateRejectsInactiveOrganization() {
        Organization existing = new Organization(new OrganizationId("o2"), "产品部", null, 1, OrganizationStatus.INACTIVE,
                null);
        when(organizationRepository.findById(new OrganizationId("o2"))).thenReturn(Optional.of(existing));

        TestIo.input("organizationId", "o2");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, () -> service.deactivate("o2", "admin-1"));
        verify(organizationRepository, never()).save(any(Organization.class));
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
