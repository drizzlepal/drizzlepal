package com.drizzlepal.domains.auth.application.admin;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.drizzlepal.commons.security.PermissionDeniedException;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.EntityNotFoundAppException;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.ResourceAppServiceImpl;
import com.drizzlepal.domains.auth.application.dto.CreateResourceAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateResourceAppDto;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;
import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResourceAdminServiceImplTest {

    private ResourceRepositoryDomainRepository resourceRepository;

    private TagQueryPortDomainPort tagQueryPort;

    private AuthorizationAppService authorizationService;

    private BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard;

    private ResourceAppServiceImpl service;

    @BeforeEach
    void setUp() {
        resourceRepository = mock(ResourceRepositoryDomainRepository.class);
        tagQueryPort = mock(TagQueryPortDomainPort.class);
        authorizationService = mock(AuthorizationAppService.class);
        builtInEntityDeleteGuard = mock(BuiltInEntityDeleteGuardAppPort.class);
        service = new ResourceAppServiceImpl(resourceRepository, authorizationService,
                builtInEntityDeleteGuard, mock(PermissionCachePortDomainPort.class),
                mock(DomainLogger.class), tagQueryPort);
    }

    @Test
    void createPersistsTagId() {
        when(tagQueryPort.findByIds(List.of("tag-1"))).thenReturn(List.of(tagInfo("tag-1")));
        when(resourceRepository.save(any(ResourceDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new CreateResourceAppDto("api.demo.page", "API", "演示页面", "tag-1"), "admin-1");

        ArgumentCaptor<ResourceDomainAggregate> captor = ArgumentCaptor.forClass(ResourceDomainAggregate.class);
        verify(resourceRepository).save(captor.capture());
        TestIo.input("tagId", "tag-1");
        TestIo.output("tagId", result.getTagId());
        assertEquals("tag-1", result.getTagId());
        assertEquals("tag-1", captor.getValue().getTagId());
    }

    @Test
    void createWithoutTagLeavesTagIdNull() {
        when(resourceRepository.save(any(ResourceDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new CreateResourceAppDto("api.demo.page", "API", "演示页面", null), "admin-1");

        TestIo.output("tagId", result.getTagId());
        assertNull(result.getTagId());
        verify(tagQueryPort, never()).findByIds(any());
    }

    @Test
    void createRejectsUnknownTag() {
        when(tagQueryPort.findByIds(List.of("missing"))).thenReturn(List.of());

        TestIo.input("tagId", "missing");
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class,
                () -> service.create(new CreateResourceAppDto("api.demo.page", "API", "演示页面", "missing"), "admin-1"));
        verify(resourceRepository, never()).save(any(ResourceDomainAggregate.class));
    }

    @Test
    void updateChangesTagAndPreservesBuiltIn() {
        ResourceDomainAggregate existed = new ResourceDomainAggregate(new ResourceIdDomainValueObj("api.demo.page"),
                ResourceTypeDomainEnum.API, "演示页面");
        existed.setBuiltIn(true);
        when(resourceRepository.findById(new ResourceIdDomainValueObj("api.demo.page")))
                .thenReturn(Optional.of(existed));
        when(tagQueryPort.findByIds(List.of("tag-2"))).thenReturn(List.of(tagInfo("tag-2")));
        when(resourceRepository.save(any(ResourceDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdateResourceAppDto("api.demo.page", "API", "演示页面", "tag-2"), "admin-1");

        TestIo.input("tagId", "tag-2");
        TestIo.output("tagId", result.getTagId());
        TestIo.output("builtIn", result.isBuiltIn());
        assertEquals("tag-2", result.getTagId());
        assertTrue(result.isBuiltIn());
    }

    @Test
    void updateClearsTag() {
        ResourceDomainAggregate existed = new ResourceDomainAggregate(new ResourceIdDomainValueObj("api.demo.page"),
                ResourceTypeDomainEnum.API, "演示页面");
        existed.bindTag("tag-1");
        when(resourceRepository.findById(new ResourceIdDomainValueObj("api.demo.page")))
                .thenReturn(Optional.of(existed));
        when(resourceRepository.save(any(ResourceDomainAggregate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.update(new UpdateResourceAppDto("api.demo.page", "API", "演示页面", null), "admin-1");

        TestIo.output("tagId", result.getTagId());
        assertNull(result.getTagId());
        verify(tagQueryPort, never()).findByIds(any());
    }

    @Test
    void updateRejectsUnknownTag() {
        ResourceDomainAggregate existed = new ResourceDomainAggregate(new ResourceIdDomainValueObj("api.demo.page"),
                ResourceTypeDomainEnum.API, "演示页面");
        when(resourceRepository.findById(new ResourceIdDomainValueObj("api.demo.page")))
                .thenReturn(Optional.of(existed));
        when(tagQueryPort.findByIds(List.of("missing"))).thenReturn(List.of());

        TestIo.input("tagId", "missing");
        TestIo.output("exception", EntityNotFoundAppException.class.getSimpleName());
        assertThrows(EntityNotFoundAppException.class,
                () -> service.update(new UpdateResourceAppDto("api.demo.page", "API", "演示页面", "missing"), "admin-1"));
        verify(resourceRepository, never()).save(any(ResourceDomainAggregate.class));
    }

    @Test
    void deleteRejectsBuiltInResource() {
        ResourceDomainAggregate existed = new ResourceDomainAggregate(new ResourceIdDomainValueObj("api.built.in"),
                ResourceTypeDomainEnum.API, "内置资源");
        existed.setBuiltIn(true);
        when(resourceRepository.findById(new ResourceIdDomainValueObj("api.built.in")))
                .thenReturn(Optional.of(existed));
        doThrow(new PermissionDeniedException("无权访问资源: button.admin.builtin.delete",
                "button.admin.builtin.delete")).when(builtInEntityDeleteGuard).checkAccess();

        TestIo.input("id", "api.built.in");
        TestIo.output("exception", PermissionDeniedException.class.getSimpleName());
        assertThrows(PermissionDeniedException.class,
                () -> service.delete("api.built.in", "admin-1"));
        verify(resourceRepository, never()).deleteById(any());
    }

    @Test
    void deleteAllowsBuiltInResourceWhenBuiltinDeleteGranted() {
        ResourceDomainAggregate existed = new ResourceDomainAggregate(new ResourceIdDomainValueObj("api.built.in"),
                ResourceTypeDomainEnum.API, "内置资源");
        existed.setBuiltIn(true);
        when(resourceRepository.findById(new ResourceIdDomainValueObj("api.built.in")))
                .thenReturn(Optional.of(existed));
        doNothing().when(builtInEntityDeleteGuard).checkAccess();

        service.delete("api.built.in", "admin-1");

        TestIo.input("id", "api.built.in");
        TestIo.output("deleted", true);
        verify(resourceRepository).deleteById(new ResourceIdDomainValueObj("api.built.in"));
    }

    @Test
    void deleteAllowsRegularResource() {
        ResourceDomainAggregate existed = new ResourceDomainAggregate(new ResourceIdDomainValueObj("api.regular"),
                ResourceTypeDomainEnum.API, "普通资源");
        when(resourceRepository.findById(new ResourceIdDomainValueObj("api.regular"))).thenReturn(Optional.of(existed));

        service.delete("api.regular", "admin-1");

        TestIo.input("id", "api.regular");
        TestIo.output("deleted", true);
        verify(resourceRepository).deleteById(new ResourceIdDomainValueObj("api.regular"));
    }

    private TagInfoDomainValueObj tagInfo(String id) {
        return new TagInfoDomainValueObj(id, "标签-" + id, List.of("cat-1"), "#ff0000", null);
    }

}