package com.drizzlepal.domains.tag.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.PermissionDeniedException;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.dto.CreateTagAppDto;
import com.drizzlepal.domains.tag.application.dto.MergeTagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagAppDto;
import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;
import com.drizzlepal.domains.tag.application.port.TagReferenceAppPort;
import com.drizzlepal.domains.tag.application.service.TagAppService;
import com.drizzlepal.domains.tag.application.service.TagAppServiceImpl;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.domain.exception.TagAliasDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotProvidedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagMergeInvalidExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagNotFoundExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagReferencedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagSlugDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tag.domain.port.TagCachePortDomainPort;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TagAdminServiceImplTest {

    private static final String OPERATOR_ID = "user-1";

    private InMemoryTagRepository tagRepository;
    private InMemoryTagCategoryRepository tagCategoryRepository;
    private TagAuthorizationAppPort tagAuthorizationPort;
    private BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard;
    private TagReferenceAppPort tagReferencePort;
    private TagAppService service;

    @BeforeEach
    void setUp() {
        tagRepository = new InMemoryTagRepository();
        tagCategoryRepository = new InMemoryTagCategoryRepository();
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Category", null, 1, null));
        tagAuthorizationPort = mock(TagAuthorizationAppPort.class);
        when(tagAuthorizationPort.resolveDataScope(any(), any())).thenReturn(TagDataScopeAppDto.all(OPERATOR_ID));
        builtInEntityDeleteGuard = mock(BuiltInEntityDeleteGuardAppPort.class);
        tagReferencePort = mock(TagReferenceAppPort.class);
        when(tagReferencePort.count(any())).thenReturn(0L);
        when(tagReferencePort.remap(any(), any())).thenReturn(0L);
        service = new TagAppServiceImpl(tagRepository, tagCategoryRepository, mock(TagCachePortDomainPort.class),
                mock(DomainLogger.class), tagAuthorizationPort, builtInEntityDeleteGuard, tagReferencePort);
    }

    private static TagDomainAggregate tag(String id, String name, String... categoryIds) {
        Set<TagCategoryIdDomainValueObj> cats = new LinkedHashSet<>();
        for (String categoryId : categoryIds) {
            cats.add(new TagCategoryIdDomainValueObj(categoryId));
        }
        return new TagDomainAggregate(new TagIdDomainValueObj(id), name, null, "#111", null, cats);
    }

    @Test
    void create_shouldCreateTag() {
        var result = service.create((new CreateTagAppDto("Java", "java", List.of("c1"), "#fff000", "language", null)),
                OPERATOR_ID);

        TestIo.input("name", "Java");
        TestIo.output("tagId", result.getId());
        assertEquals("Java", result.getName());
        assertEquals(List.of("c1"), result.getCategoryIds());
    }

    @Test
    void create_shouldSupportMultipleCategories() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Other", null, 2, null));

        var result = service.create((new CreateTagAppDto("Java", "java", List.of("c1", "c2"), "#fff000", null, null)),
                OPERATOR_ID);

        TestIo.input("categoryIds", "c1,c2");
        TestIo.output("categoryIds", String.join(",", result.getCategoryIds()));
        assertEquals(2, result.getCategoryIds().size());
        assertTrue(result.getCategoryIds().contains("c1"));
        assertTrue(result.getCategoryIds().contains("c2"));
    }

    @Test
    void update_shouldModifyTag() {
        tagRepository.save(tag("t1", "Old", "c1"));

        var result = service.update((new UpdateTagAppDto("t1", "New", "new", List.of("c1"), "#111", "updated", null)),
                OPERATOR_ID);

        TestIo.input("tagId", "t1");
        TestIo.output("name", result.getName());
        assertEquals("New", result.getName());
    }

    @Test
    void page_shouldFilterByCategory() {
        tagRepository.save(tag("t1", "Java", "c1"));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Other", null, 2, null));
        tagRepository.save(tag("t2", "Ops", "c2"));

        var page = service.page(new Pageable(1, 10), null, "c1", OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Java", page.getRecords().get(0).getName());
    }

    @Test
    void create_shouldRejectMissingCategory() {
        TestIo.input("categoryId", "missing");
        TestIo.output("exception", TagCategoryNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNotFoundExceptionDomainException.class, () -> service
                .create((new CreateTagAppDto("Java", null, List.of("missing"), "#fff", null, null)), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectEmptyCategories() {
        TestIo.input("categoryIds", "[]");
        TestIo.output("exception", TagCategoryNotProvidedExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNotProvidedExceptionDomainException.class,
                () -> service.create((new CreateTagAppDto("Java", null, List.of(), "#fff", null, null)), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectDuplicateName() {
        tagRepository.save(tag("t1", "Java", "c1"));

        TestIo.input("name", "Java");
        TestIo.output("exception", TagNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagNameDuplicateExceptionDomainException.class, () -> service
                .create((new CreateTagAppDto("Java", null, List.of("c1"), "#222", null, null)), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectSameNameInDifferentCategory() {
        tagRepository.save(tag("t1", "Java", "c1"));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Other", null, 2, null));

        TestIo.input("name", "Java");
        TestIo.input("categoryId", "c2");
        TestIo.output("exception", TagNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagNameDuplicateExceptionDomainException.class, () -> service
                .create((new CreateTagAppDto("Java", null, List.of("c2"), "#111", null, null)), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectDuplicateSlug() {
        tagRepository.save(new TagDomainAggregate(new TagIdDomainValueObj("t1"), "Java", "java", "#111", null,
                Set.of(new TagCategoryIdDomainValueObj("c1"))));

        TestIo.input("slug", "java");
        TestIo.output("exception", TagSlugDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagSlugDuplicateExceptionDomainException.class, () -> service
                .create((new CreateTagAppDto("Kotlin", "java", List.of("c1"), "#222", null, null)), OPERATOR_ID));
    }

    @Test
    void update_shouldRejectNameTaken() {
        tagRepository.save(tag("t1", "Java", "c1"));
        tagRepository.save(tag("t2", "Ops", "c1"));

        TestIo.input("tagId", "t2");
        TestIo.input("name", "Java");
        TestIo.output("exception", TagNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagNameDuplicateExceptionDomainException.class, () -> service
                .update((new UpdateTagAppDto("t2", "Java", null, List.of("c1"), "#222", null, null)), OPERATOR_ID));
    }

    @Test
    void update_shouldAllowKeepingOwnName() {
        tagRepository.save(tag("t1", "Java", "c1"));

        var result = service.update((new UpdateTagAppDto("t1", "Java", "java", List.of("c1"), "#111", null, null)),
                OPERATOR_ID);

        TestIo.input("tagId", "t1");
        TestIo.input("name", "Java");
        TestIo.output("name", result.getName());
        assertEquals("Java", result.getName());
    }

    @Test
    void findByIds_shouldReturnMatchingTags() {
        tagRepository.save(tag("t1", "Java", "c1"));
        tagRepository.save(tag("t2", "Ops", "c1"));

        var result = service.findByIds(List.of("t1", "t2", "missing"), OPERATOR_ID);

        TestIo.input("tagIds", "t1,t2,missing");
        TestIo.output("count", result.size());
        assertEquals(2, result.size());
    }

    @Test
    void page_shouldFilterByCreatedByWhenSelfScope() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tags.page"))
                .thenReturn(new TagDataScopeAppDto(OPERATOR_ID, true, Set.of(), Set.of(), Set.of(), Set.of()));
        TagDomainAggregate mine = tag("t1", "Mine", "c1");
        TagDomainAggregate other = tag("t2", "Other", "c1");
        other.setCreatedBy("user-2");
        mine.setCreatedBy(OPERATOR_ID);
        tagRepository.save(mine);
        tagRepository.save(other);

        var page = service.page(new Pageable(1, 10), null, null, OPERATOR_ID);

        TestIo.input("operatorId", OPERATOR_ID);
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Mine", page.getRecords().get(0).getName());
    }

    @Test
    void page_shouldFilterByCategoryWhitelist() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tags.page"))
                .thenReturn(new TagDataScopeAppDto(OPERATOR_ID, false, Set.of("c1"), Set.of(), Set.of(), Set.of()));
        tagRepository.save(tag("t1", "Java", "c1"));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Other", null, 2, null));
        tagRepository.save(tag("t2", "Ops", "c2"));

        var page = service.page(new Pageable(1, 10), null, null, OPERATOR_ID);

        TestIo.input("categoryWhitelist", "c1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Java", page.getRecords().get(0).getName());
    }

    @Test
    void page_shouldExcludeCategoryBlacklist() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tags.page"))
                .thenReturn(new TagDataScopeAppDto(OPERATOR_ID, false, Set.of(), Set.of("c1"), Set.of(), Set.of()));
        tagRepository.save(tag("t1", "Java", "c1"));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Other", null, 2, null));
        tagRepository.save(tag("t2", "Ops", "c2"));

        var page = service.page(new Pageable(1, 10), null, null, OPERATOR_ID);

        TestIo.input("categoryBlacklist", "c1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Ops", page.getRecords().get(0).getName());
    }

    @Test
    void page_shouldCombineCategoryAndTagWhitelistsWithAnd() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tags.page"))
                .thenReturn(new TagDataScopeAppDto(OPERATOR_ID, false, Set.of("c1"), Set.of(), Set.of("t1"), Set.of()));
        tagRepository.save(tag("t1", "Java", "c1"));
        tagRepository.save(tag("t2", "Go", "c1"));

        var page = service.page(new Pageable(1, 10), null, null, OPERATOR_ID);

        TestIo.input("categoryWhitelist", "c1");
        TestIo.input("tagWhitelist", "t1");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Java", page.getRecords().get(0).getName());
    }

    @Test
    void page_shouldLetBlacklistWinOverWhitelist() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tags.page")).thenReturn(
                new TagDataScopeAppDto(OPERATOR_ID, false, Set.of("c1"), Set.of("c1"), Set.of("t1"), Set.of("t1")));
        tagRepository.save(tag("t1", "Java", "c1"));

        var page = service.page(new Pageable(1, 10), null, null, OPERATOR_ID);

        TestIo.input("categoryWhitelist", "c1");
        TestIo.input("categoryBlacklist", "c1");
        TestIo.output("total", page.getTotal());
        assertEquals(0, page.getTotal());
    }

    @Test
    void update_shouldRejectOtherUsersTagWhenSelfScope() {
        TagDomainAggregate other = tag("t1", "Other", "c1");
        other.setCreatedBy("user-2");
        tagRepository.save(other);
        doThrow(new AccessDeniedException("仅允许操作授权范围内的标签数据")).when(tagAuthorizationPort).ensureTagInScope(any(), any(),
                any(), any(), any());

        TestIo.input("tagId", "t1");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service
                .update((new UpdateTagAppDto("t1", "New", null, List.of("c1"), "#222", null, null)), OPERATOR_ID));
    }

    @Test
    void delete_shouldRejectBuiltInTag() {
        TagDomainAggregate builtIn = tag("t1", "接口", "c1");
        builtIn.setBuiltIn(true);
        tagRepository.save(builtIn);
        doThrow(new PermissionDeniedException("无权访问资源: button.admin.builtin.delete",
                "button.admin.builtin.delete")).when(builtInEntityDeleteGuard).checkAccess();

        TestIo.input("tagId", "t1");
        TestIo.output("exception", PermissionDeniedException.class.getSimpleName());
        assertThrows(PermissionDeniedException.class, () -> service.delete("t1", OPERATOR_ID));
    }

    @Test
    void delete_shouldAllowBuiltInTagWhenBuiltinDeleteGranted() {
        TagDomainAggregate builtIn = tag("t1", "接口", "c1");
        builtIn.setBuiltIn(true);
        tagRepository.save(builtIn);
        doNothing().when(builtInEntityDeleteGuard).checkAccess();

        service.delete("t1", OPERATOR_ID);

        TestIo.input("tagId", "t1");
        TestIo.output("deleted", true);
        assertEquals(0, tagRepository.findAll().size());
    }

    @Test
    void create_shouldStoreAliases() {
        var result = service.create(
                new CreateTagAppDto("Java", "java", List.of("c1"), "#fff000", "language", List.of("java", "jdk")),
                OPERATOR_ID);

        TestIo.input("aliases", List.of("java", "jdk"));
        TestIo.output("aliases", result.getAliases());
        assertEquals(List.of("java", "jdk"), result.getAliases());
    }

    @Test
    void create_shouldRejectBlankAndDuplicateAliases() {
        var duplicate = assertThrows(TagAliasDuplicateExceptionDomainException.class,
                () -> service.create(
                        new CreateTagAppDto("Java", null, List.of("c1"), "#fff000", null, List.of("java", "java")),
                        OPERATOR_ID));

        TestIo.input("aliases", List.of("java", "java"));
        TestIo.output("exception", TagAliasDuplicateExceptionDomainException.class.getSimpleName());
        assertTrue(duplicate.getMessage().contains("java"));
    }

    @Test
    void create_shouldRejectAliasOwnedByAnotherTag() {
        TagDomainAggregate kotlin = tag("t1", "Kotlin", "c1");
        kotlin.addAlias("kotlin");
        tagRepository.save(kotlin);

        var exception = assertThrows(TagAliasDuplicateExceptionDomainException.class,
                () -> service.create(
                        new CreateTagAppDto("Java", null, List.of("c1"), "#fff000", null, List.of("kotlin")),
                        OPERATOR_ID));

        TestIo.input("existingTagName", "Kotlin");
        TestIo.input("attemptedAlias", "kotlin");
        TestIo.output("exception", TagAliasDuplicateExceptionDomainException.class.getSimpleName());
        assertTrue(exception.getMessage().contains("kotlin"));
    }

    @Test
    void update_shouldReplaceAliases() {
        tagRepository.save(tag("t1", "Java", "c1"));

        var result = service.update(
                new UpdateTagAppDto("t1", "Java", "java", List.of("c1"), "#111", null, List.of("jdk17", "openjdk")),
                OPERATOR_ID);

        TestIo.input("newAliases", List.of("jdk17", "openjdk"));
        TestIo.output("aliases", result.getAliases());
        assertEquals(List.of("jdk17", "openjdk"), result.getAliases());
    }

    @Test
    void delete_shouldRejectWhenTagIsReferenced() {
        tagRepository.save(tag("t1", "Java", "c1"));
        when(tagReferencePort.count("t1")).thenReturn(3L);

        var exception = assertThrows(TagReferencedExceptionDomainException.class,
                () -> service.delete("t1", OPERATOR_ID));

        TestIo.input("tagId", "t1");
        TestIo.input("referenceCount", 3);
        TestIo.output("exception", TagReferencedExceptionDomainException.class.getSimpleName());
        assertTrue(exception.getMessage().contains("3"));
        assertEquals(1, tagRepository.findAll().size());
    }

    @Test
    void merge_shouldRemapReferencesAndAbsorbCategoriesAliasesAndUsage() {
        TagDomainAggregate source = tag("t1", "Java", "c1");
        source.addAlias("jdk");
        source.setUsageCount(2);
        tagRepository.save(source);
        TagDomainAggregate target = tag("t2", "JVM", "c2");
        target.setUsageCount(5);
        tagRepository.save(target);
        when(tagReferencePort.remap("t1", "t2")).thenReturn(4L);

        var result = service.merge(new MergeTagAppDto("t1", "t2"), OPERATOR_ID);

        TestIo.input("sourceId", "t1");
        TestIo.input("targetId", "t2");
        TestIo.output("mergedUsageCount", result.getUsageCount());
        assertEquals("t2", result.getId());
        assertEquals(7, result.getUsageCount());
        assertEquals(List.of("c1", "c2"), result.getCategoryIds().stream().sorted().toList());
        assertTrue(result.getAliases().contains("jdk"));
        assertEquals(1, tagRepository.findAll().size());
    }

    @Test
    void merge_shouldRejectSameTag() {
        tagRepository.save(tag("t1", "Java", "c1"));

        TestIo.input("sourceId", "t1");
        TestIo.input("targetId", "t1");
        TestIo.output("exception", TagMergeInvalidExceptionDomainException.class.getSimpleName());
        assertThrows(TagMergeInvalidExceptionDomainException.class,
                () -> service.merge(new MergeTagAppDto("t1", "t1"), OPERATOR_ID));
    }

    @Test
    void merge_shouldRejectMissingSource() {
        tagRepository.save(tag("t2", "JVM", "c1"));

        TestIo.input("sourceId", "missing");
        TestIo.input("targetId", "t2");
        TestIo.output("exception", TagNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(TagNotFoundExceptionDomainException.class,
                () -> service.merge(new MergeTagAppDto("missing", "t2"), OPERATOR_ID));
    }

    private PageResult<TagDomainAggregate> page(List<TagDomainAggregate> all, int page, int size, String keyword,
            TagCategoryIdDomainValueObj categoryId, TagDataScopeAppDto scope) {
        List<TagDomainAggregate> filtered = all.stream()
                .filter(tag -> keyword == null || keyword.isBlank() || tag.getName().contains(keyword))
                .filter(tag -> categoryId == null || tag.belongsToCategory(categoryId))
                .filter(tag -> scope.allowsTag(tag.getId().getValue(),
                        tag.getCategoryIds().stream().map(TagCategoryIdDomainValueObj::getValue).toList(),
                        tag.getCreatedBy()))
                .toList();
        return new PageResult<>(filtered, filtered.size(), page, size);
    }

    private static class InMemoryTagCategoryRepository implements TagCategoryRepositoryDomainRepository {
        private final List<TagCategoryDomainAggregate> store = new ArrayList<>();

        public TagCategoryDomainAggregate save(TagCategoryDomainAggregate category) {
            store.removeIf(it -> it.getId().equals(category.getId()));
            store.add(category);
            return category;
        }

        public Optional<TagCategoryDomainAggregate> findById(TagCategoryIdDomainValueObj id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst();
        }

        public List<TagCategoryDomainAggregate> findAll() {
            return new ArrayList<>(store);
        }

        public boolean existsByNameAndIdNot(String name, TagCategoryIdDomainValueObj id) {
            return store.stream().anyMatch(it -> it.getName().equals(name) && (id == null || !id.equals(it.getId())));
        }

        public void deleteById(TagCategoryIdDomainValueObj id) {
            store.removeIf(it -> it.getId().equals(id));
        }

        @Override
        public PageResult<TagCategoryDomainAggregate> findPage(int page, int size, String keyword, Boolean selfOnly,
                String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds) {
            List<TagCategoryDomainAggregate> filtered = store.stream()
                    .filter(it -> keyword == null || it.getName().contains(keyword))
                    .filter(it -> blackCategoryIds == null || !blackCategoryIds.contains(it.getId().getValue()))
                    .filter(it -> whiteCategoryIds == null || whiteCategoryIds.isEmpty()
                            || whiteCategoryIds.contains(it.getId().getValue()))
                    .toList();
            int from = Math.min((page - 1) * size, filtered.size());
            int to = Math.min(from + size, filtered.size());
            return new PageResult<>(filtered.subList(from, to), filtered.size(), page, size);
        }
    }

    private static class InMemoryTagRepository implements TagRepositoryDomainRepository {
        private final List<TagDomainAggregate> store = new ArrayList<>();

        public TagDomainAggregate save(TagDomainAggregate tag) {
            store.removeIf(it -> it.getId().equals(tag.getId()));
            store.add(tag);
            return tag;
        }

        public Optional<TagDomainAggregate> findById(TagIdDomainValueObj id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst();
        }

        public List<TagDomainAggregate> findAll() {
            return new ArrayList<>(store);
        }

        public List<TagDomainAggregate> findByCategoryId(TagCategoryIdDomainValueObj categoryId) {
            return store.stream().filter(it -> it.belongsToCategory(categoryId)).toList();
        }

        public boolean existsByNameAndIdNot(String name, TagIdDomainValueObj id) {
            return store.stream().anyMatch(it -> it.getName().equals(name) && (id == null || !id.equals(it.getId())));
        }

        public boolean existsBySlugAndIdNot(String slug, TagIdDomainValueObj id) {
            return store.stream().anyMatch(
                    it -> slug != null && slug.equals(it.getSlug()) && (id == null || !id.equals(it.getId())));
        }

        public List<String> findColorsByIdNot(TagIdDomainValueObj id) {
            return store.stream()
                    .filter(it -> it.getColor() != null && !it.getColor().isBlank()
                            && (id == null || !id.equals(it.getId())))
                    .map(TagDomainAggregate::getColor).toList();
        }

        public boolean existsByAnyCategoryId(TagCategoryIdDomainValueObj categoryId) {
            return store.stream().anyMatch(it -> it.belongsToCategory(categoryId));
        }

        public Set<TagCategoryIdDomainValueObj> findCategoryIdsByTagId(TagIdDomainValueObj id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst()
                    .map(TagDomainAggregate::getCategoryIds).orElseGet(() -> Set.of());
        }

        public boolean existsByAliasAndIdNot(String alias, TagIdDomainValueObj id) {
            return store.stream()
                    .anyMatch(it -> it.getAliases().contains(alias) && (id == null || !id.equals(it.getId())));
        }

        public Optional<TagDomainAggregate> findByAlias(String alias) {
            return store.stream().filter(it -> it.getAliases().contains(alias)).findFirst();
        }

        public Set<String> findAliasesByTagId(TagIdDomainValueObj id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst().map(TagDomainAggregate::getAliases)
                    .orElseGet(() -> Set.of());
        }

        public void updateUsageCount(TagIdDomainValueObj id, int usageCount) {
            store.stream().filter(it -> it.getId().equals(id)).findFirst()
                    .ifPresent(it -> it.setUsageCount(usageCount));
        }

        public void deleteById(TagIdDomainValueObj id) {
            store.removeIf(it -> it.getId().equals(id));
        }

        @Override
        public PageResult<TagDomainAggregate> findPage(int page, int size, String keyword,
                TagCategoryIdDomainValueObj categoryId, Boolean selfOnly, String operatorId,
                Set<String> categoryWhitelist, Set<String> categoryBlacklist, Set<String> tagWhitelist,
                Set<String> tagBlacklist) {
            List<TagDomainAggregate> filtered = store.stream()
                    .filter(it -> keyword == null || it.getName().contains(keyword))
                    .filter(it -> categoryId == null || it.belongsToCategory(categoryId))
                    .filter(it -> !selfOnly || operatorId.equals(it.getCreatedBy()))
                    .filter(it -> categoryBlacklist == null || it.getCategoryIds().stream()
                            .noneMatch(cid -> categoryBlacklist.contains(cid.getValue())))
                    .filter(it -> categoryWhitelist == null || categoryWhitelist.isEmpty()
                            || it.getCategoryIds().stream().anyMatch(cid -> categoryWhitelist.contains(cid.getValue())))
                    .filter(it -> tagBlacklist == null || !tagBlacklist.contains(it.getId().getValue()))
                    .filter(it -> tagWhitelist == null || tagWhitelist.isEmpty()
                            || tagWhitelist.contains(it.getId().getValue()))
                    .toList();
            int from = Math.min((page - 1) * size, filtered.size());
            int to = Math.min(from + size, filtered.size());
            return new PageResult<>(filtered.subList(from, to), filtered.size(), page, size);
        }

        @Override
        public List<TagDomainAggregate> findByIds(List<TagIdDomainValueObj> ids) {
            return store.stream().filter(it -> ids.contains(it.getId())).toList();
        }
    }

}
