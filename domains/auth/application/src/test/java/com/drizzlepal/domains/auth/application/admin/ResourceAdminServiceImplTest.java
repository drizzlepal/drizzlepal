package com.drizzlepal.domains.auth.application.admin;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.admin.command.CreateResourceCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateResourceCommand;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundException;
import com.drizzlepal.domains.auth.application.query.ResourceQuery;
import com.drizzlepal.domains.auth.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.domain.port.TagInfo;
import com.drizzlepal.domains.auth.domain.port.TagQueryPort;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResourceAdminServiceImplTest {

    private ResourceRepository resourceRepository;

    private TagQueryPort tagQueryPort;

    private AuthorizationService authorizationService;

    private ResourceAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        resourceRepository = mock(ResourceRepository.class);
        tagQueryPort = mock(TagQueryPort.class);
        authorizationService = mock(AuthorizationService.class);
        service = new ResourceAdminServiceImpl(resourceRepository, mock(ResourceQuery.class), authorizationService,
                mock(PermissionCachePort.class), mock(DomainLogger.class), tagQueryPort);
    }

    @Test
    void createPersistsTagId() {
        when(tagQueryPort.findByIds(List.of("tag-1"))).thenReturn(List.of(tagInfo("tag-1")));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new CreateResourceCommand("api.demo.page", "API", "演示页面", "tag-1"), "admin-1");

        ArgumentCaptor<Resource> captor = ArgumentCaptor.forClass(Resource.class);
        verify(resourceRepository).save(captor.capture());
        TestIo.input("tagId", "tag-1");
        TestIo.output("tagId", result.getTagId());
        assertEquals("tag-1", result.getTagId());
        assertEquals("tag-1", captor.getValue().getTagId());
    }

    @Test
    void createWithoutTagLeavesTagIdNull() {
        when(resourceRepository.save(any(Resource.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new CreateResourceCommand("api.demo.page", "API", "演示页面", null), "admin-1");

        TestIo.output("tagId", result.getTagId());
        assertNull(result.getTagId());
        verify(tagQueryPort, never()).findByIds(any());
    }

    @Test
    void createRejectsUnknownTag() {
        when(tagQueryPort.findByIds(List.of("missing"))).thenReturn(List.of());

        TestIo.input("tagId", "missing");
        TestIo.output("exception", EntityNotFoundException.class.getSimpleName());
        assertThrows(EntityNotFoundException.class,
                () -> service.create(new CreateResourceCommand("api.demo.page", "API", "演示页面", "missing"), "admin-1"));
        verify(resourceRepository, never()).save(any(Resource.class));
    }

    @Test
    void updateChangesTagAndPreservesBuiltIn() {
        Resource existed = new Resource(new ResourceId("api.demo.page"), ResourceType.API, "演示页面");
        existed.setBuiltIn(true);
        when(resourceRepository.findById(new ResourceId("api.demo.page"))).thenReturn(Optional.of(existed));
        when(tagQueryPort.findByIds(List.of("tag-2"))).thenReturn(List.of(tagInfo("tag-2")));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdateResourceCommand("api.demo.page", "API", "演示页面", "tag-2"), "admin-1");

        TestIo.input("tagId", "tag-2");
        TestIo.output("tagId", result.getTagId());
        TestIo.output("builtIn", result.isBuiltIn());
        assertEquals("tag-2", result.getTagId());
        assertTrue(result.isBuiltIn());
    }

    @Test
    void updateClearsTag() {
        Resource existed = new Resource(new ResourceId("api.demo.page"), ResourceType.API, "演示页面");
        existed.setTagId("tag-1");
        when(resourceRepository.findById(new ResourceId("api.demo.page"))).thenReturn(Optional.of(existed));
        when(resourceRepository.save(any(Resource.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdateResourceCommand("api.demo.page", "API", "演示页面", null), "admin-1");

        TestIo.output("tagId", result.getTagId());
        assertNull(result.getTagId());
        verify(tagQueryPort, never()).findByIds(any());
    }

    @Test
    void updateRejectsUnknownTag() {
        Resource existed = new Resource(new ResourceId("api.demo.page"), ResourceType.API, "演示页面");
        when(resourceRepository.findById(new ResourceId("api.demo.page"))).thenReturn(Optional.of(existed));
        when(tagQueryPort.findByIds(List.of("missing"))).thenReturn(List.of());

        TestIo.input("tagId", "missing");
        TestIo.output("exception", EntityNotFoundException.class.getSimpleName());
        assertThrows(EntityNotFoundException.class,
                () -> service.update(new UpdateResourceCommand("api.demo.page", "API", "演示页面", "missing"), "admin-1"));
        verify(resourceRepository, never()).save(any(Resource.class));
    }

    @Test
    void deleteRejectsBuiltInResource() {
        Resource existed = new Resource(new ResourceId("api.built.in"), ResourceType.API, "内置资源");
        existed.setBuiltIn(true);
        when(resourceRepository.findById(new ResourceId("api.built.in"))).thenReturn(Optional.of(existed));

        TestIo.input("id", "api.built.in");
        TestIo.output("exception", BuiltInEntityProtectedException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedException.class, () -> service.delete("api.built.in", "admin-1"));
        verify(resourceRepository, never()).deleteById(any());
    }

    @Test
    void deleteAllowsBuiltInResourceWhenBuiltinDeleteGranted() {
        Resource existed = new Resource(new ResourceId("api.built.in"), ResourceType.API, "内置资源");
        existed.setBuiltIn(true);
        when(resourceRepository.findById(new ResourceId("api.built.in"))).thenReturn(Optional.of(existed));
        when(authorizationService.isResourceGranted("admin-1", "button.admin.builtin.delete")).thenReturn(true);

        service.delete("api.built.in", "admin-1");

        TestIo.input("id", "api.built.in");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        verify(resourceRepository).deleteById(new ResourceId("api.built.in"));
    }

    @Test
    void deleteAllowsRegularResource() {
        Resource existed = new Resource(new ResourceId("api.regular"), ResourceType.API, "普通资源");
        when(resourceRepository.findById(new ResourceId("api.regular"))).thenReturn(Optional.of(existed));

        service.delete("api.regular", "admin-1");

        TestIo.input("id", "api.regular");
        TestIo.output("deleted", true);
        verify(resourceRepository).deleteById(new ResourceId("api.regular"));
    }

    private TagInfo tagInfo(String id) {
        return new TagInfo(id, "标签-" + id, List.of("cat-1"), "#ff0000", null);
    }

}