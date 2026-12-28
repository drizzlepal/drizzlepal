package com.drizzlepal.domains.tag.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.dto.CreateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;
import com.drizzlepal.domains.tag.domain.port.TagCachePortDomainPort;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryDeleteNotAllowedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;
import com.drizzlepal.domains.tag.application.service.TagCategoryDomainAppService;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TagCategoryAppServiceImplDomainServiceTest {

    @Test
    void shouldCreateCategoryAndRejectDuplicate() {
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryDomainAppService domainService = mock(TagCategoryDomainAppService.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagCategoryAppServiceImpl service = new TagCategoryAppServiceImpl(catRepo, tagRepo, domainService, cache,
                logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(catRepo.existsByNameAndIdNot("心内科", null)).thenReturn(false);
        doNothing().when(domainService).validateParent(any(), any());
        TagCategoryDomainAggregate saved = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj("cat-1"), "心内科", null, 1, "心血管内科");
        saved.setCreatedBy("admin");
        when(catRepo.save(any())).thenReturn(saved);
        CreateTagCategoryAppDto cmd = new CreateTagCategoryAppDto("心内科", null, 1, "心血管内科");
        TestIo.input("name", "心内科");
        TagCategoryAppDto created = service.create(cmd, "admin");
        TestIo.output("resultName", created.getName());
        assertEquals("心内科", created.getName());
        when(catRepo.existsByNameAndIdNot("心内科", null)).thenReturn(true);
        TestIo.input("name", "心内科");
        TestIo.output("exception", TagCategoryNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNameDuplicateExceptionDomainException.class, () -> service.create(cmd, "admin"));
    }

    @Test
    void shouldUpdateAndFindAndDelete() {
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryDomainAppService domainService = mock(TagCategoryDomainAppService.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagCategoryAppServiceImpl service = new TagCategoryAppServiceImpl(catRepo, tagRepo, domainService, cache,
                logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        TagCategoryDomainAggregate cat = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj("cat-1"), "心内科", null, 1, "心血管内科");
        cat.setCreatedBy("admin");
        when(catRepo.findById(new TagCategoryIdDomainValueObj("cat-1"))).thenReturn(Optional.of(cat));
        when(catRepo.existsByNameAndIdNot("心内科二", new TagCategoryIdDomainValueObj("cat-1"))).thenReturn(false);
        doNothing().when(domainService).validateParent(any(), any());
        when(catRepo.save(any())).thenReturn(cat);
        UpdateTagCategoryAppDto cmd = new UpdateTagCategoryAppDto("cat-1", "心内科二", null, 5, "新简介");
        TestIo.input("id", "cat-1");
        TestIo.output("name", service.update(cmd, "admin").getName());
        assertEquals("心内科二", service.update(cmd, "admin").getName());
        when(catRepo.findById(new TagCategoryIdDomainValueObj("cat-9"))).thenReturn(Optional.empty());
        UpdateTagCategoryAppDto cmd9 = new UpdateTagCategoryAppDto("cat-9", "心内科", null, 1, null);
        TestIo.input("id", "cat-9");
        TestIo.output("exception", TagCategoryNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNotFoundExceptionDomainException.class, () -> service.update(cmd9, "admin"));
        TagCategoryAppDto found = service.findById("cat-1", "admin");
        TestIo.output("foundName", found.getName());
        assertEquals("心内科二", found.getName());
        when(tagRepo.existsByAnyCategoryId(new TagCategoryIdDomainValueObj("cat-1"))).thenReturn(false);
        service.delete("cat-1", "admin");
        verify(catRepo).deleteById(new TagCategoryIdDomainValueObj("cat-1"));
        verify(cache, times(3)).evictAll();
    }

    @Test
    void shouldThrowWhenDeleteHasChildrenOrTags() {
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryDomainAppService domainService = mock(TagCategoryDomainAppService.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagCategoryAppServiceImpl service = new TagCategoryAppServiceImpl(catRepo, tagRepo, domainService, cache,
                logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        TagCategoryDomainAggregate cat = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj("cat-1"), "心内科", null, 1, "心血管内科");
        cat.setCreatedBy("admin");
        when(catRepo.findById(new TagCategoryIdDomainValueObj("cat-1"))).thenReturn(Optional.of(cat));
        when(tagRepo.existsByAnyCategoryId(new TagCategoryIdDomainValueObj("cat-1"))).thenReturn(true);
        TestIo.input("id", "cat-1");
        TestIo.output("exception", TagCategoryDeleteNotAllowedExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryDeleteNotAllowedExceptionDomainException.class, () -> service.delete("cat-1", "admin"));
        when(catRepo.findAll()).thenReturn(List.of());
        TestIo.output("exception2", TagCategoryDeleteNotAllowedExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryDeleteNotAllowedExceptionDomainException.class, () -> service.delete("cat-1", "admin"));
    }

    @Test
    void shouldFindTreeAndTagTreeAndPage() {
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryDomainAppService domainService = mock(TagCategoryDomainAppService.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagCategoryAppServiceImpl service = new TagCategoryAppServiceImpl(catRepo, tagRepo, domainService, cache,
                logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class));
        when(catRepo.findAll()).thenReturn(List.of());
        when(tagRepo.findAll()).thenReturn(List.of());
        when(authz.resolveDataScope(anyString(), anyString())).thenReturn(TagDataScopeAppDto.all("admin"));
        TestIo.output("treeSize", service.findTree("admin").size());
        assertEquals(0, service.findTree("admin").size());
        TestIo.output("tagTreeSize", service.findTagTree("admin").size());
        assertEquals(0, service.findTagTree("admin").size());
        when(catRepo.findPage(1, 10, null, false, "admin", Set.of(), Set.of()))
                .thenReturn(new PageResult<>(List.of(), 0, 1, 10));
        TestIo.output("pageTotal", service.page(new Pageable(1, 10), null, "admin").getTotal());
        assertEquals(0, service.page(new Pageable(1, 10), null, "admin").getTotal());
    }

}
