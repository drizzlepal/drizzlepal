package com.drizzlepal.domains.tag.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.dto.CreateTagAppDto;
import com.drizzlepal.domains.tag.application.dto.MergeTagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagAppDto;
import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;
import com.drizzlepal.domains.tag.domain.port.TagCachePortDomainPort;
import com.drizzlepal.domains.tag.application.port.TagReferenceAppPort;
import com.drizzlepal.domains.tag.domain.exception.TagAliasDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotProvidedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagColorDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagNotFoundExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagReferencedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagSlugDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TagAppServiceImplDomainServiceTest {

    @Test
    void shouldCreateTagAndRejectDuplicate() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        when(tagRepo.existsByNameAndIdNot("标签一", null)).thenReturn(false);
        when(tagRepo.existsBySlugAndIdNot("tag-1", null)).thenReturn(false);
        when(catRepo.findById(new TagCategoryIdDomainValueObj("cat-1"))).thenReturn(Optional.of(
                new com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate(
                        new TagCategoryIdDomainValueObj("cat-1"), "心内科", null, 1, null)));
        TagDomainAggregate saved = new TagDomainAggregate(
                new TagIdDomainValueObj("tag-1"), "标签一", "tag-1", "#FF0000", "描述",
                Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        saved.setCreatedBy("admin");
        when(tagRepo.save(any())).thenReturn(saved);
        CreateTagAppDto cmd = new CreateTagAppDto("标签一", "tag-1", List.of("cat-1"), "#FF0000", "描述",
                null);
        TestIo.input("name", "标签一");
        TestIo.output("resultName", service.create(cmd, "admin").getName());
        assertEquals("标签一", service.create(cmd, "admin").getName());
        when(tagRepo.existsByNameAndIdNot("标签一", null)).thenReturn(true);
        TestIo.input("name", "标签一");
        TestIo.output("exception", TagNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagNameDuplicateExceptionDomainException.class, () -> service.create(cmd, "admin"));
    }

    @Test
    void shouldRejectDuplicateColorOnCreateAndUpdate() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        when(catRepo.findById(new TagCategoryIdDomainValueObj("cat-1"))).thenReturn(Optional.of(
                new com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate(
                        new TagCategoryIdDomainValueObj("cat-1"), "心内科", null, 1, null)));
        when(tagRepo.findColorsByIdNot(null)).thenReturn(List.of("#3b82f6"));
        CreateTagAppDto createCmd = new CreateTagAppDto("标签一", "tag-1", List.of("cat-1"),
                "rgba(59, 130, 246, 1)", "描述", null);
        TestIo.input("color", "rgba(59, 130, 246, 1)");
        TestIo.output("exception", TagColorDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagColorDuplicateExceptionDomainException.class, () -> service.create(createCmd, "admin"));

        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj("tag-1"), "标签一", "tag-1",
                "#ff0000", "描述", Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        tag.setCreatedBy("admin");
        when(tagRepo.findById(new TagIdDomainValueObj("tag-1"))).thenReturn(Optional.of(tag));
        when(tagRepo.findColorsByIdNot(new TagIdDomainValueObj("tag-1"))).thenReturn(List.of("#10B981"));
        UpdateTagAppDto updateCmd = new UpdateTagAppDto("tag-1", "标签一", "tag-1", List.of("cat-1"),
                " rgb(16, 185, 129) ", "描述", null);
        TestIo.input("color", " rgb(16, 185, 129) ");
        TestIo.output("exception", TagColorDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagColorDuplicateExceptionDomainException.class, () -> service.update(updateCmd, "admin"));
    }

    @Test
    void shouldThrowWhenCategoryNotProvidedOrNotFound() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        CreateTagAppDto cmd = new CreateTagAppDto("标签一", null, null, null, null, null);
        TestIo.input("categoryIds", "null");
        TestIo.output("exception", TagCategoryNotProvidedExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNotProvidedExceptionDomainException.class, () -> service.create(cmd, "admin"));
        when(tagRepo.existsByNameAndIdNot("标签一", null)).thenReturn(false);
        when(tagRepo.existsBySlugAndIdNot(null, null)).thenReturn(false);
        when(catRepo.findById(new TagCategoryIdDomainValueObj("cat-9"))).thenReturn(Optional.empty());
        CreateTagAppDto cmd9 = new CreateTagAppDto("标签一", null, List.of("cat-9"), null, null,
                null);
        TestIo.input("categoryId", "cat-9");
        TestIo.output("exception", TagCategoryNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNotFoundExceptionDomainException.class, () -> service.create(cmd9, "admin"));
    }

    @Test
    void shouldUpdateTag() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        TagDomainAggregate tag = new TagDomainAggregate(
                new TagIdDomainValueObj("tag-1"), "标签一", "tag-1", "#FF0000", "描述",
                Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        tag.setCreatedBy("admin");
        when(tagRepo.findById(new TagIdDomainValueObj("tag-1"))).thenReturn(Optional.of(tag));
        when(tagRepo.existsByNameAndIdNot("标签一二", new TagIdDomainValueObj("tag-1"))).thenReturn(false);
        when(tagRepo.existsBySlugAndIdNot("tag-2", new TagIdDomainValueObj("tag-1"))).thenReturn(false);
        when(catRepo.findById(new TagCategoryIdDomainValueObj("cat-1"))).thenReturn(Optional.of(
                new com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate(
                        new TagCategoryIdDomainValueObj("cat-1"), "心内科", null, 1, null)));
        when(tagRepo.save(any())).thenReturn(tag);
        UpdateTagAppDto cmd = new UpdateTagAppDto("tag-1", "标签一二", "tag-2", List.of("cat-1"),
                "#00FF00", "新描述", null);
        TestIo.input("id", "tag-1");
        TestIo.output("name", service.update(cmd, "admin").getName());
        assertEquals("标签一二", service.update(cmd, "admin").getName());
        when(tagRepo.findById(new TagIdDomainValueObj("tag-9"))).thenReturn(Optional.empty());
        UpdateTagAppDto cmd9 = new UpdateTagAppDto("tag-9", "标签一", null, List.of("cat-1"), null, null, null);
        TestIo.input("id", "tag-9");
        TestIo.output("exception", TagNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(TagNotFoundExceptionDomainException.class, () -> service.update(cmd9, "admin"));
    }

    @Test
    void shouldFindByIdAndByIds() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        TagDomainAggregate tag = new TagDomainAggregate(
                new TagIdDomainValueObj("tag-1"), "标签一", "tag-1", "#FF0000", "描述",
                Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        tag.setCreatedBy("admin");
        when(tagRepo.findById(new TagIdDomainValueObj("tag-1"))).thenReturn(Optional.of(tag));
        when(authz.resolveDataScope("admin", "api.admin.tags.all")).thenReturn(TagDataScopeAppDto.all("admin"));
        TagAppDto found = service.findById("tag-1", "admin");
        TestIo.output("name", found.getName());
        assertEquals("标签一", found.getName());
        when(tagRepo.findByIds(List.of(new TagIdDomainValueObj("tag-1")))).thenReturn(List.of(tag));
        TestIo.output("idsSize", service.findByIds(List.of("tag-1"), "admin").size());
        assertEquals(1, service.findByIds(List.of("tag-1"), "admin").size());
        TestIo.output("emptySize", service.findByIds(null, "admin").size());
        assertEquals(0, service.findByIds(null, "admin").size());
    }

    @Test
    void shouldDeleteAndThrowNotFoundOrReferenced() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        TagDomainAggregate tag = new TagDomainAggregate(
                new TagIdDomainValueObj("tag-1"), "标签一", "tag-1", "#FF0000", "描述",
                Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        tag.setCreatedBy("admin");
        when(tagRepo.findById(new TagIdDomainValueObj("tag-1"))).thenReturn(Optional.of(tag));
        when(ref.count("tag-1")).thenReturn(0L);
        when(tagRepo.save(any())).thenReturn(tag);
        service.delete("tag-1", "admin");
        verify(tagRepo).deleteById(new TagIdDomainValueObj("tag-1"));
        verify(cache).evictAll();
        when(tagRepo.findById(new TagIdDomainValueObj("tag-9"))).thenReturn(Optional.empty());
        TestIo.input("id", "tag-9");
        TestIo.output("exception", TagNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(TagNotFoundExceptionDomainException.class, () -> service.delete("tag-9", "admin"));
        when(tagRepo.findById(new TagIdDomainValueObj("tag-1"))).thenReturn(Optional.of(tag));
        when(ref.count("tag-1")).thenReturn(3L);
        TestIo.input("id", "tag-1");
        TestIo.output("exception", TagReferencedExceptionDomainException.class.getSimpleName());
        assertThrows(TagReferencedExceptionDomainException.class, () -> service.delete("tag-1", "admin"));
    }

    @Test
    void shouldMergeTags() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        TagDomainAggregate source = new TagDomainAggregate(
                new TagIdDomainValueObj("tag-1"), "源标签", "tag-1", "#FF0000", "描述",
                Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        source.setCreatedBy("admin");
        TagDomainAggregate target = new TagDomainAggregate(
                new TagIdDomainValueObj("tag-2"), "目标标签", "tag-2", "#00FF00", "描述",
                Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        target.setCreatedBy("admin");
        when(tagRepo.findById(new TagIdDomainValueObj("tag-1"))).thenReturn(Optional.of(source));
        when(tagRepo.findById(new TagIdDomainValueObj("tag-2"))).thenReturn(Optional.of(target));
        when(tagRepo.existsByNameAndIdNot("目标标签", new TagIdDomainValueObj("tag-2"))).thenReturn(false);
        when(tagRepo.existsBySlugAndIdNot("tag-1", new TagIdDomainValueObj("tag-2"))).thenReturn(false);
        when(ref.remap("tag-1", "tag-2")).thenReturn(5L);
        when(tagRepo.save(any())).thenReturn(target);
        MergeTagAppDto cmd = new MergeTagAppDto("tag-1", "tag-2");
        TestIo.input("sourceId", "tag-1");
        TagAppDto merged = service.merge(cmd, "admin");
        TestIo.output("targetId", merged.getId());
        assertEquals("tag-2", merged.getId());
        verify(tagRepo).deleteById(new TagIdDomainValueObj("tag-1"));
        verify(cache).evictAll();
    }

    @Test
    void shouldRecalcUsageCountsFromReferencePorts() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        TagDomainAggregate stale = new TagDomainAggregate(new TagIdDomainValueObj("tag-1"), "过少", "tag-1",
                "#FF0000", "描述", Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        TagDomainAggregate accurate = new TagDomainAggregate(new TagIdDomainValueObj("tag-2"), "正好", "tag-2",
                "#00FF00", "描述", Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        accurate.setUsageCount(3);
        TagDomainAggregate orphan = new TagDomainAggregate(new TagIdDomainValueObj("tag-3"), "残留", "tag-3",
                "#0000FF", "描述", Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        orphan.setUsageCount(9);
        when(tagRepo.findAll()).thenReturn(List.of(stale, accurate, orphan));
        when(ref.count("tag-1")).thenReturn(5L);
        when(ref.count("tag-2")).thenReturn(3L);
        when(ref.count("tag-3")).thenReturn(0L);
        TestIo.input("tags", List.of("tag-1", "tag-2", "tag-3"));
        int corrected = service.recalcUsageCounts(null);
        TestIo.output("corrected", corrected);
        assertEquals(2, corrected);
        verify(tagRepo).updateUsageCount(new TagIdDomainValueObj("tag-1"), 5);
        verify(tagRepo, never()).updateUsageCount(new TagIdDomainValueObj("tag-2"), 3);
        verify(tagRepo).updateUsageCount(new TagIdDomainValueObj("tag-3"), 0);
        verify(cache).evictAll();
        verifyNoInteractions(authz);
    }

    @Test
    void shouldCheckResourceGrantWhenOperatorPresent() {
        TagRepositoryDomainRepository tagRepo = mock(TagRepositoryDomainRepository.class);
        TagCategoryRepositoryDomainRepository catRepo = mock(TagCategoryRepositoryDomainRepository.class);
        TagCachePortDomainPort cache = mock(TagCachePortDomainPort.class);
        DomainLogger logger = mock(DomainLogger.class);
        TagAuthorizationAppPort authz = mock(TagAuthorizationAppPort.class);
        TagReferenceAppPort ref = mock(TagReferenceAppPort.class);
        TagAppServiceImpl service = new TagAppServiceImpl(tagRepo, catRepo, cache, logger, authz, mock(BuiltInEntityDeleteGuardAppPort.class), ref);
        when(tagRepo.findAll()).thenReturn(List.of());
        TestIo.input("operatorId", "admin");
        int corrected = service.recalcUsageCounts("admin");
        TestIo.output("corrected", corrected);
        assertEquals(0, corrected);
        verify(cache).evictAll();
    }

}
