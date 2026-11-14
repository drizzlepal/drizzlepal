package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.application.dto.CreateOrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationAppDto;
import com.drizzlepal.domains.auth.application.dto.OrganizationNodeAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateOrganizationAppDto;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.domain.exception.OrganizationNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.OrganizationDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.CategoryInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrganizationAppServiceImplTestDomainService {

    private OrganizationDomainAggregate organization(String id, String name, OrganizationIdDomainValueObj parentId,
            List<String> tagIds) {
        OrganizationDomainAggregate org = new OrganizationDomainAggregate(new OrganizationIdDomainValueObj(id), name,
                parentId, 1, OrganizationStatusDomainEnum.ACTIVE, "描述");
        org.setTagIds(tagIds);
        org.markCreated("admin");
        org.markUpdated("admin");
        return org;
    }

    @Test
    void shouldCreateOrganizationWithoutParent() {
        OrganizationRepositoryDomainRepository repo = mock(OrganizationRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        OrganizationAppServiceImpl service = new OrganizationAppServiceImpl(repo, authz, logger, tagQueryPort,
                new OrganizationTagAppService());
        when(repo.existsByNameAndIdNot("总部", null)).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CreateOrganizationAppDto cmd = new CreateOrganizationAppDto("org-1", "总部", null, 1, "描述", List.of());
        TestIo.input("name", "总部");
        TestIo.output("resultName", service.create(cmd, "admin").getName());
        assertEquals("总部", service.create(cmd, "admin").getName());
        when(repo.existsByNameAndIdNot("总部", null)).thenReturn(true);
        TestIo.output("exception", OrganizationNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(OrganizationNameDuplicateExceptionDomainException.class, () -> service.create(cmd, "admin"));
    }

    @Test
    void shouldCreateOrganizationWithParentAndTags() {
        OrganizationRepositoryDomainRepository repo = mock(OrganizationRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        OrganizationAppServiceImpl service = new OrganizationAppServiceImpl(repo, authz, logger, tagQueryPort,
                new OrganizationTagAppService());
        OrganizationDomainAggregate parent = organization("org-0", "总部", null, List.of("tag-p"));
        when(repo.existsByNameAndIdNot("分部", null)).thenReturn(false);
        when(repo.findById(new OrganizationIdDomainValueObj("org-0"))).thenReturn(Optional.of(parent));
        when(tagQueryPort.findByIds(anyList())).thenReturn(List.of(
                new TagInfoDomainValueObj("tag-p", "父标签", List.of("cat-1"), "#fff", "d"),
                new TagInfoDomainValueObj("tag-c", "子标签", List.of("cat-2"), "#000", "d")));
        when(tagQueryPort.findCategoryTree()).thenReturn(List.of(
                new CategoryInfoDomainValueObj("cat-1", "一级", null, List.of(
                        new CategoryInfoDomainValueObj("cat-2", "二级", "cat-1", List.of())))));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CreateOrganizationAppDto cmd = new CreateOrganizationAppDto("org-1", "分部", "org-0", 1, "描述",
                List.of("tag-c"));
        TestIo.input("name", "分部");
        TestIo.output("parent", service.create(cmd, "admin").getParentId());
        assertEquals("org-0", service.create(cmd, "admin").getParentId());
    }

    @Test
    void shouldThrowWhenParentMissingOnCreate() {
        OrganizationRepositoryDomainRepository repo = mock(OrganizationRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        OrganizationAppServiceImpl service = new OrganizationAppServiceImpl(repo, authz, logger, tagQueryPort,
                new OrganizationTagAppService());
        when(repo.existsByNameAndIdNot("分部", null)).thenReturn(false);
        when(repo.findById(new OrganizationIdDomainValueObj("org-9"))).thenReturn(Optional.empty());
        CreateOrganizationAppDto cmd = new CreateOrganizationAppDto("org-1", "分部", "org-9", 1, "描述",
                List.of("tag-c"));
        TestIo.input("parentId", "org-9");
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class, () -> service.create(cmd, "admin"));
    }

    @Test
    void shouldUpdateOrganization() {
        OrganizationRepositoryDomainRepository repo = mock(OrganizationRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        OrganizationAppServiceImpl service = new OrganizationAppServiceImpl(repo, authz, logger, tagQueryPort,
                new OrganizationTagAppService());
        OrganizationDomainAggregate org = organization("org-1", "总部", null, List.of());
        when(repo.findById(new OrganizationIdDomainValueObj("org-1"))).thenReturn(Optional.of(org));
        when(repo.existsByNameAndIdNot("新总部", new OrganizationIdDomainValueObj("org-1"))).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        UpdateOrganizationAppDto cmd = new UpdateOrganizationAppDto("org-1", "新总部", null, 2, "新描述", List.of());
        TestIo.input("id", "org-1");
        TestIo.output("name", service.update(cmd, "admin").getName());
        assertEquals("新总部", service.update(cmd, "admin").getName());
        when(repo.findById(new OrganizationIdDomainValueObj("org-9"))).thenReturn(Optional.empty());
        UpdateOrganizationAppDto cmd9 = new UpdateOrganizationAppDto("org-9", "x", null, 1, null, List.of());
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class, () -> service.update(cmd9, "admin"));
    }

    @Test
    void shouldFindByIdAndPageAndDelete() {
        OrganizationRepositoryDomainRepository repo = mock(OrganizationRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        OrganizationAppServiceImpl service = new OrganizationAppServiceImpl(repo, authz, logger, tagQueryPort,
                new OrganizationTagAppService());
        OrganizationDomainAggregate org = organization("org-1", "总部", null, List.of());
        when(repo.findById(new OrganizationIdDomainValueObj("org-1"))).thenReturn(Optional.of(org));
        when(repo.findPage(1, 10, null)).thenReturn(new PageResult<>(List.of(org), 1, 1, 10));
        TestIo.input("id", "org-1");
        TestIo.output("name", service.findById("org-1", "admin").getName());
        assertEquals("总部", service.findById("org-1", "admin").getName());
        assertEquals(1, service.page(new Pageable(1, 10), null, "admin").getTotal());
        service.delete("org-1", "admin");
        verify(repo).deleteById(new OrganizationIdDomainValueObj("org-1"));
        when(repo.findById(new OrganizationIdDomainValueObj("org-9"))).thenReturn(Optional.empty());
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class, () -> service.findById("org-9", "admin"));
    }

    @Test
    void shouldBuildTree() {
        OrganizationRepositoryDomainRepository repo = mock(OrganizationRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        OrganizationAppServiceImpl service = new OrganizationAppServiceImpl(repo, authz, logger, tagQueryPort,
                new OrganizationTagAppService());
        OrganizationDomainAggregate parent = organization("org-1", "总部", null, List.of());
        OrganizationDomainAggregate child = organization("org-2", "分部",
                new OrganizationIdDomainValueObj("org-1"), List.of());
        when(repo.findAll()).thenReturn(List.of(parent, child));
        TestIo.input("operatorId", "admin");
        List<OrganizationNodeAppDto> tree = service.findTree("admin");
        TestIo.output("treeSize", tree.size());
        assertEquals(1, tree.size());
        assertEquals(1, tree.get(0).getChildren().size());
    }

    @Test
    void shouldActivateAndDeactivate() {
        OrganizationRepositoryDomainRepository repo = mock(OrganizationRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        OrganizationAppServiceImpl service = new OrganizationAppServiceImpl(repo, authz, logger, tagQueryPort,
                new OrganizationTagAppService());
        OrganizationDomainAggregate org = organization("org-1", "总部", null, List.of());
        when(repo.findById(new OrganizationIdDomainValueObj("org-1"))).thenReturn(Optional.of(org));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        TestIo.input("id", "org-1");
        OrganizationAppDto deactivated = service.deactivate("org-1", "admin");
        TestIo.output("deactivatedStatus", deactivated.getStatus());
        assertEquals(OrganizationStatusDomainEnum.INACTIVE, deactivated.getStatus());
        OrganizationAppDto activated = service.activate("org-1", "admin");
        assertEquals(OrganizationStatusDomainEnum.ACTIVE, activated.getStatus());
        when(repo.findById(new OrganizationIdDomainValueObj("org-9"))).thenReturn(Optional.empty());
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class, () -> service.activate("org-9", "admin"));
        assertThrows(EntityNotFoundAppException.class, () -> service.deactivate("org-9", "admin"));
    }

    @Test
    void shouldSkipChildTagValidationForEdgeCases() {
        OrganizationRepositoryDomainRepository repo = mock(OrganizationRepositoryDomainRepository.class);
        AuthorizationAppService authz = mock(AuthorizationAppService.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQueryPort = mock(TagQueryPortDomainPort.class);
        OrganizationAppServiceImpl service = new OrganizationAppServiceImpl(repo, authz, logger, tagQueryPort,
                new OrganizationTagAppService());
        OrganizationDomainAggregate parentNoTags = organization("org-0", "总部", null, List.of());
        when(repo.existsByNameAndIdNot("分部", null)).thenReturn(false);
        when(repo.findById(new OrganizationIdDomainValueObj("org-0"))).thenReturn(Optional.of(parentNoTags));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        CreateOrganizationAppDto cmd = new CreateOrganizationAppDto("org-1", "分部", "org-0", 1, "描述",
                List.of("tag-c"));
        TestIo.input("parentTags", "empty");
        TestIo.output("created", service.create(cmd, "admin").getName());
        assertEquals("分部", service.create(cmd, "admin").getName());

        OrganizationDomainAggregate parentWithTags = organization("org-0", "总部", null, List.of("tag-p"));
        when(repo.findById(new OrganizationIdDomainValueObj("org-0"))).thenReturn(Optional.of(parentWithTags));
        CreateOrganizationAppDto blankTags = new CreateOrganizationAppDto("org-2", "分部2", "org-0", 1, "描述",
                List.of(" ", ""));
        when(repo.existsByNameAndIdNot("分部2", null)).thenReturn(false);
        TestIo.output("blankTags", service.create(blankTags, "admin").getName());
        assertNotNull(service.create(blankTags, "admin"));

        when(tagQueryPort.findByIds(anyList())).thenReturn(List.of(
                new TagInfoDomainValueObj("tag-p", "父标签", List.of(), "#fff", "d"),
                new TagInfoDomainValueObj("tag-c2", "子标签", List.of(), "#000", "d")));
        CreateOrganizationAppDto noCategoryTags = new CreateOrganizationAppDto("org-3", "分部3", "org-0", 1, "描述",
                List.of("tag-c2"));
        when(repo.existsByNameAndIdNot("分部3", null)).thenReturn(false);
        assertNotNull(service.create(noCategoryTags, "admin"));
    }

}
