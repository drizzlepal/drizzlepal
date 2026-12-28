package com.drizzlepal.domains.tool.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.commons.security.PermissionDeniedException;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tool.application.dto.CreateToolAppDto;
import com.drizzlepal.domains.tool.application.dto.ToolAppDto;
import com.drizzlepal.domains.tool.application.dto.UpdateToolAppDto;
import com.drizzlepal.domains.tool.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.tool.application.port.ToolAuthorizationAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolCodeDuplicateExceptionDomainException;
import com.drizzlepal.domains.tool.domain.exception.ToolNotFoundExceptionDomainException;
import com.drizzlepal.domains.tool.domain.exception.ToolTagNotFoundExceptionDomainException;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.enums.ToolCategoryDomainEnum;
import com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;
import com.drizzlepal.domains.tool.domain.repository.ToolRepositoryDomainRepository;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ToolAdminAppServiceImplTest {

    @Test
    void shouldCreateToolWithDefaultsAndUniqueCode() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(repo.existsByCode(anyString(), isNull())).thenReturn(false);
        ToolDomainAggregate saved = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "名", null, null,
                null, true, 0, false, null);
        when(repo.save(any())).thenReturn(saved);
        CreateToolAppDto cmd = new CreateToolAppDto("code", "名", null, null, null, null, null, null);
        TestIo.input("code", "code");
        TestIo.output("resultCode", service.create(cmd, "u1").getCode());
        assertEquals("code", service.create(cmd, "u1").getCode());
    }

    @Test
    void shouldThrowWhenCodeDuplicate() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(repo.existsByCode(anyString(), isNull())).thenReturn(true);
        CreateToolAppDto cmd = new CreateToolAppDto("code", "名", null, null, null, null, null, null);
        TestIo.input("code", "code");
        TestIo.output("exception", ToolCodeDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(ToolCodeDuplicateExceptionDomainException.class, () -> service.create(cmd, "u1"));
    }

    @Test
    void shouldParseCategoryAndDefaults() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(repo.existsByCode(anyString(), isNull())).thenReturn(false);
        ToolDomainAggregate saved = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "名", null,
                ToolCategoryDomainEnum.NETWORK, null, true, 0, false, null);
        when(repo.save(any())).thenReturn(saved);
        CreateToolAppDto cmd = new CreateToolAppDto("code", "名", null, "NETWORK", null, true, 3, null);
        ToolAppDto result = service.create(cmd, "u1");
        TestIo.input("category", "NETWORK");
        TestIo.output("resultCategory", result.getCategory());
        assertEquals(ToolCategoryDomainEnum.NETWORK.name(), result.getCategory());
    }

    @Test
    void shouldThrowWhenTagNotFound() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(repo.existsByCode(anyString(), isNull())).thenReturn(false);
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        CreateToolAppDto cmd = new CreateToolAppDto("code", "名", null, null, null, null, null,
                List.of("missing-tag"));
        TestIo.input("tagId", "missing-tag");
        TestIo.output("exception", ToolTagNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ToolTagNotFoundExceptionDomainException.class, () -> service.create(cmd, "u1"));
    }

    @Test
    void shouldUpdateTool() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        ToolDomainAggregate existing = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "旧名", null,
                null, null, true, 0, false, null);
        when(repo.findById(new ToolIdDomainValueObj("t-1"))).thenReturn(Optional.of(existing));
        when(repo.existsByCode(anyString(), anyString())).thenReturn(false);
        when(repo.save(any())).thenReturn(existing);
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        UpdateToolAppDto cmd = new UpdateToolAppDto("t-1", "新名", "描", "NETWORK", null, false, 5, null);
        TestIo.input("id", "t-1");
        TestIo.output("resultName", service.update(cmd, "u1").getName());
        assertEquals("新名", service.update(cmd, "u1").getName());
        assertEquals(ToolCategoryDomainEnum.NETWORK.name(), service.update(cmd, "u1").getCategory());
        assertFalse(service.update(cmd, "u1").isEnabled());
        assertEquals(5, service.update(cmd, "u1").getSortOrder());
    }

    @Test
    void shouldThrowWhenToolNotFound() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(repo.findById(new ToolIdDomainValueObj("t-9"))).thenReturn(Optional.empty());
        UpdateToolAppDto cmd = new UpdateToolAppDto("t-9", "名", null, null, null, null, null, null);
        TestIo.input("id", "t-9");
        TestIo.output("exception", ToolNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ToolNotFoundExceptionDomainException.class, () -> service.update(cmd, "u1"));
    }

    @Test
    void shouldFindByIdAndPageAndDelete() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        ToolDomainAggregate existing = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "名", null,
                null, null, true, 0, false, null);
        when(repo.findById(new ToolIdDomainValueObj("t-1"))).thenReturn(Optional.of(existing));
        when(repo.findPage(0, 0, null, null, false, null))
                .thenReturn(new PageResult<>(List.of(existing), 1, 1, 10));
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        TestIo.input("id", "t-1");
        TestIo.output("findName", service.findById("t-1", "u1").getName());
        assertEquals("名", service.findById("t-1", "u1").getName());
        assertEquals(1, service.page(mock(Pageable.class), null, null, "u1").getTotal());
        service.delete("t-1", "u1");
        verify(repo).deleteById(new ToolIdDomainValueObj("t-1"));
    }

    @Test
    void shouldDeleteBuiltinOnlyWhenAuthorized() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        BuiltInEntityDeleteGuardAppPort guard = mock(BuiltInEntityDeleteGuardAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, guard);
        ToolDomainAggregate builtin = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "名", null,
                null, null, true, 0, true, null);
        when(repo.findById(new ToolIdDomainValueObj("t-1"))).thenReturn(Optional.of(builtin));
        doThrow(new PermissionDeniedException("无权访问资源: button.admin.builtin.delete",
                "button.admin.builtin.delete")).when(guard).checkAccess();
        TestIo.input("builtin", true);
        TestIo.output("authorized", false);
        TestIo.output("exception",
                PermissionDeniedException.class.getName());
        assertThrows(PermissionDeniedException.class, () -> service.delete("t-1", "u1"));
        doNothing().when(guard).checkAccess();
        when(repo.findById(new ToolIdDomainValueObj("t-1"))).thenReturn(Optional.of(builtin));
        service.delete("t-1", "u1");
        verify(repo).deleteById(new ToolIdDomainValueObj("t-1"));
    }

    @Test
    void shouldUpdateWithNullOptionalFields() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        ToolDomainAggregate existing = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "旧名", "旧描",
                ToolCategoryDomainEnum.CRYPTO, "icon", true, 0, false, null);
        when(repo.findById(new ToolIdDomainValueObj("t-1"))).thenReturn(Optional.of(existing));
        when(repo.existsByCode(anyString(), anyString())).thenReturn(false);
        when(repo.save(any())).thenReturn(existing);
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        // name/category/enabled/sortOrder 全为 null → 保留原值
        UpdateToolAppDto cmd = new UpdateToolAppDto("t-1", null, null, null, null, null, null, null);
        ToolAppDto result = service.update(cmd, "u1");
        TestIo.input("name", "null");
        TestIo.output("name", result.getName());
        assertEquals("旧名", result.getName());
        assertNull(result.getDescription());
        assertEquals(ToolCategoryDomainEnum.CRYPTO.name(), result.getCategory());
        assertNull(result.getIcon());
        assertTrue(result.isEnabled());
        assertEquals(0, result.getSortOrder());
    }

    @Test
    void shouldCreateWithValidTags() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(repo.existsByCode(anyString(), isNull())).thenReturn(false);
        ToolDomainAggregate saved = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "名", null,
                ToolCategoryDomainEnum.NETWORK, null, true, 0, false, List.of("tag-1"));
        when(repo.save(any())).thenReturn(saved);
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "标签一", List.of("cat-1"), "#FF0000", "描");
        when(tagQuery.findByIds(List.of("tag-1"))).thenReturn(List.of(tag));
        CreateToolAppDto cmd = new CreateToolAppDto("code", "名", null, null, null, null, null,
                List.of("tag-1"));
        TestIo.input("tagIds", "[tag-1]");
        TestIo.output("resultTags", service.create(cmd, "u1").getTags().size());
        assertEquals(1, service.create(cmd, "u1").getTags().size());
    }

    @Test
    void shouldThrowWhenFindByIdNotFound() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(repo.findById(new ToolIdDomainValueObj("t-9"))).thenReturn(Optional.empty());
        TestIo.input("id", "t-9");
        TestIo.output("exception", ToolNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(ToolNotFoundExceptionDomainException.class, () -> service.findById("t-9", "u1"));
    }

    @Test
    void shouldPageWithNonNullCategory() {
        ToolRepositoryDomainRepository repo = mock(ToolRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagQueryPortDomainPort tagQuery = mock(TagQueryPortDomainPort.class);
        ToolAuthorizationAppPort authz = mock(ToolAuthorizationAppPort.class);
        ToolAdminAppServiceImpl service = new ToolAdminAppServiceImpl(repo, logger, tagQuery, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        ToolDomainAggregate existing = new ToolDomainAggregate(new ToolIdDomainValueObj("t-1"), "code", "名", null,
                null, null, true, 0, false, null);
        when(repo.findById(new ToolIdDomainValueObj("t-1"))).thenReturn(Optional.of(existing));
        when(repo.findPage(0, 0, null, "CRYPTO", false, null))
                .thenReturn(new PageResult<>(List.of(existing), 1, 1, 10));
        when(tagQuery.findByIds(anyList())).thenReturn(List.of());
        TestIo.input("category", "CRYPTO");
        TestIo.output("total", service.page(mock(Pageable.class), null, "CRYPTO", "u1").getTotal());
        assertEquals(1, service.page(mock(Pageable.class), null, "CRYPTO", "u1").getTotal());
    }

}
