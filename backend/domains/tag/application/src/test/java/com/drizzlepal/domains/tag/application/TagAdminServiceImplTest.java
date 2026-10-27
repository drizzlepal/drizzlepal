package com.drizzlepal.domains.tag.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagAdminServiceImpl;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.MergeTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.tag.application.port.TagReferencePort;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.domain.exception.TagAliasDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotProvidedException;
import com.drizzlepal.domains.tag.domain.exception.TagMergeInvalidException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.TagNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.TagReferencedException;
import com.drizzlepal.domains.tag.domain.exception.TagSlugDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tag.domain.port.TagCachePort;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TagAdminServiceImplTest {

    private static final String OPERATOR_ID = "user-1";

    private InMemoryTagRepository tagRepository;
    private InMemoryTagCategoryRepository tagCategoryRepository;
    private TagAuthorizationPort tagAuthorizationPort;
    private TagReferencePort tagReferencePort;
    private TagAdminService service;

    @BeforeEach
    void setUp() {
        tagRepository = new InMemoryTagRepository();
        tagCategoryRepository = new InMemoryTagCategoryRepository();
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Category", null, 1, null));
        tagAuthorizationPort = mock(TagAuthorizationPort.class);
        when(tagAuthorizationPort.resolveDataScope(any(), any())).thenReturn(TagDataScopeResult.all(OPERATOR_ID));
        tagReferencePort = mock(TagReferencePort.class);
        when(tagReferencePort.count(any())).thenReturn(0L);
        when(tagReferencePort.remap(any(), any())).thenReturn(0L);
        service = new TagAdminServiceImpl(tagRepository, tagCategoryRepository, mock(TagCachePort.class),
                mock(DomainLogger.class), tagAuthorizationPort, tagReferencePort);
    }

    private static Tag tag(String id, String name, String... categoryIds) {
        Set<TagCategoryId> cats = new LinkedHashSet<>();
        for (String categoryId : categoryIds) {
            cats.add(new TagCategoryId(categoryId));
        }
        return new Tag(new TagId(id), name, null, "#111", null, cats);
    }

    @Test
    void create_shouldCreateTag() {
        var result = service.create((new CreateTagCommand("Java", null, List.of("c1"), "#fff000", "language", null)),
                OPERATOR_ID);

        TestIo.input("name", "Java");
        TestIo.output("tagId", result.getId());
        assertEquals("Java", result.getName());
        assertEquals(List.of("c1"), result.getCategoryIds());
    }

    @Test
    void create_shouldSupportMultipleCategories() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));

        var result = service.create((new CreateTagCommand("Java", null, List.of("c1", "c2"), "#fff000", null, null)),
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

        var result = service.update((new UpdateTagCommand("t1", "New", null, List.of("c1"), "#111", "updated", null)),
                OPERATOR_ID);

        TestIo.input("tagId", "t1");
        TestIo.output("name", result.getName());
        assertEquals("New", result.getName());
    }

    @Test
    void page_shouldFilterByCategory() {
        tagRepository.save(tag("t1", "Java", "c1"));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));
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
        TestIo.output("exception", TagCategoryNotFoundException.class.getSimpleName());
        assertThrows(TagCategoryNotFoundException.class, () -> service
                .create((new CreateTagCommand("Java", null, List.of("missing"), "#fff", null, null)), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectEmptyCategories() {
        TestIo.input("categoryIds", "[]");
        TestIo.output("exception", TagCategoryNotProvidedException.class.getSimpleName());
        assertThrows(TagCategoryNotProvidedException.class,
                () -> service.create((new CreateTagCommand("Java", null, List.of(), "#fff", null, null)), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectDuplicateName() {
        tagRepository.save(tag("t1", "Java", "c1"));

        TestIo.input("name", "Java");
        TestIo.output("exception", TagNameDuplicateException.class.getSimpleName());
        assertThrows(TagNameDuplicateException.class, () -> service
                .create((new CreateTagCommand("Java", null, List.of("c1"), "#222", null, null)), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectSameNameInDifferentCategory() {
        tagRepository.save(tag("t1", "Java", "c1"));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));

        TestIo.input("name", "Java");
        TestIo.input("categoryId", "c2");
        TestIo.output("exception", TagNameDuplicateException.class.getSimpleName());
        assertThrows(TagNameDuplicateException.class, () -> service
                .create((new CreateTagCommand("Java", null, List.of("c2"), "#111", null, null)), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectDuplicateSlug() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", "java", "#111", null, Set.of(new TagCategoryId("c1"))));

        TestIo.input("slug", "java");
        TestIo.output("exception", TagSlugDuplicateException.class.getSimpleName());
        assertThrows(TagSlugDuplicateException.class, () -> service
                .create((new CreateTagCommand("Kotlin", "java", List.of("c1"), "#222", null, null)), OPERATOR_ID));
    }

    @Test
    void update_shouldRejectNameTaken() {
        tagRepository.save(tag("t1", "Java", "c1"));
        tagRepository.save(tag("t2", "Ops", "c1"));

        TestIo.input("tagId", "t2");
        TestIo.input("name", "Java");
        TestIo.output("exception", TagNameDuplicateException.class.getSimpleName());
        assertThrows(TagNameDuplicateException.class, () -> service
                .update((new UpdateTagCommand("t2", "Java", null, List.of("c1"), "#222", null, null)), OPERATOR_ID));
    }

    @Test
    void update_shouldAllowKeepingOwnName() {
        tagRepository.save(tag("t1", "Java", "c1"));

        var result = service.update((new UpdateTagCommand("t1", "Java", null, List.of("c1"), "#111", null, null)),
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
    void create_shouldRejectWhenResourceNotGranted() {
        doThrow(new AccessDeniedException("无权访问资源: api.admin.tags.create")).when(tagAuthorizationPort)
                .ensureResourceGranted(OPERATOR_ID, "api.admin.tags.create");

        TestIo.input("resourceId", "api.admin.tags.create");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service
                .create((new CreateTagCommand("Java", null, List.of("c1"), "#fff", null, null)), OPERATOR_ID));
    }

    @Test
    void page_shouldFilterByCreatedByWhenSelfScope() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tags.page"))
                .thenReturn(new TagDataScopeResult(OPERATOR_ID, true, Set.of(), Set.of(), Set.of(), Set.of()));
        Tag mine = tag("t1", "Mine", "c1");
        Tag other = tag("t2", "Other", "c1");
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
                .thenReturn(new TagDataScopeResult(OPERATOR_ID, false, Set.of("c1"), Set.of(), Set.of(), Set.of()));
        tagRepository.save(tag("t1", "Java", "c1"));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));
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
                .thenReturn(new TagDataScopeResult(OPERATOR_ID, false, Set.of(), Set.of("c1"), Set.of(), Set.of()));
        tagRepository.save(tag("t1", "Java", "c1"));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));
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
                .thenReturn(new TagDataScopeResult(OPERATOR_ID, false, Set.of("c1"), Set.of(), Set.of("t1"), Set.of()));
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
                new TagDataScopeResult(OPERATOR_ID, false, Set.of("c1"), Set.of("c1"), Set.of("t1"), Set.of("t1")));
        tagRepository.save(tag("t1", "Java", "c1"));

        var page = service.page(new Pageable(1, 10), null, null, OPERATOR_ID);

        TestIo.input("categoryWhitelist", "c1");
        TestIo.input("categoryBlacklist", "c1");
        TestIo.output("total", page.getTotal());
        assertEquals(0, page.getTotal());
    }

    @Test
    void update_shouldRejectOtherUsersTagWhenSelfScope() {
        Tag other = tag("t1", "Other", "c1");
        other.setCreatedBy("user-2");
        tagRepository.save(other);
        doThrow(new AccessDeniedException("仅允许操作授权范围内的标签数据")).when(tagAuthorizationPort).ensureTagInScope(any(), any(),
                any(), any(), any());

        TestIo.input("tagId", "t1");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class, () -> service
                .update((new UpdateTagCommand("t1", "New", null, List.of("c1"), "#222", null, null)), OPERATOR_ID));
    }

    @Test
    void delete_shouldRejectBuiltInTag() {
        Tag builtIn = tag("t1", "接口", "c1");
        builtIn.setBuiltIn(true);
        tagRepository.save(builtIn);

        TestIo.input("tagId", "t1");
        TestIo.output("exception", BuiltInEntityProtectedException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedException.class, () -> service.delete("t1", OPERATOR_ID));
    }

    @Test
    void delete_shouldAllowBuiltInTagWhenBuiltinDeleteGranted() {
        Tag builtIn = tag("t1", "接口", "c1");
        builtIn.setBuiltIn(true);
        tagRepository.save(builtIn);
        when(tagAuthorizationPort.isResourceGranted(OPERATOR_ID, "button.admin.builtin.delete")).thenReturn(true);

        service.delete("t1", OPERATOR_ID);

        TestIo.input("tagId", "t1");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        assertEquals(0, tagRepository.findAll().size());
    }

    @Test
    void create_shouldStoreAliases() {
        var result = service.create(
                new CreateTagCommand("Java", null, List.of("c1"), "#fff000", "language", List.of("java", "jdk")),
                OPERATOR_ID);

        TestIo.input("aliases", List.of("java", "jdk"));
        TestIo.output("aliases", result.getAliases());
        assertEquals(List.of("java", "jdk"), result.getAliases());
    }

    @Test
    void create_shouldRejectBlankAndDuplicateAliases() {
        var duplicate = assertThrows(TagAliasDuplicateException.class,
                () -> service.create(
                        new CreateTagCommand("Java", null, List.of("c1"), "#fff000", null, List.of("java", "java")),
                        OPERATOR_ID));

        TestIo.input("aliases", List.of("java", "java"));
        TestIo.output("exception", TagAliasDuplicateException.class.getSimpleName());
        assertTrue(duplicate.getMessage().contains("java"));
    }

    @Test
    void create_shouldRejectAliasOwnedByAnotherTag() {
        Tag kotlin = tag("t1", "Kotlin", "c1");
        kotlin.addAlias("kotlin");
        tagRepository.save(kotlin);

        var exception = assertThrows(TagAliasDuplicateException.class,
                () -> service.create(
                        new CreateTagCommand("Java", null, List.of("c1"), "#fff000", null, List.of("kotlin")),
                        OPERATOR_ID));

        TestIo.input("existingTagName", "Kotlin");
        TestIo.input("attemptedAlias", "kotlin");
        TestIo.output("exception", TagAliasDuplicateException.class.getSimpleName());
        assertTrue(exception.getMessage().contains("kotlin"));
    }

    @Test
    void update_shouldReplaceAliases() {
        tagRepository.save(tag("t1", "Java", "c1"));

        var result = service.update(
                new UpdateTagCommand("t1", "Java", null, List.of("c1"), "#111", null, List.of("jdk17", "openjdk")),
                OPERATOR_ID);

        TestIo.input("newAliases", List.of("jdk17", "openjdk"));
        TestIo.output("aliases", result.getAliases());
        assertEquals(List.of("jdk17", "openjdk"), result.getAliases());
    }

    @Test
    void delete_shouldRejectWhenTagIsReferenced() {
        tagRepository.save(tag("t1", "Java", "c1"));
        when(tagReferencePort.count("t1")).thenReturn(3L);

        var exception = assertThrows(TagReferencedException.class, () -> service.delete("t1", OPERATOR_ID));

        TestIo.input("tagId", "t1");
        TestIo.input("referenceCount", 3);
        TestIo.output("exception", TagReferencedException.class.getSimpleName());
        assertTrue(exception.getMessage().contains("3"));
        assertEquals(1, tagRepository.findAll().size());
    }

    @Test
    void merge_shouldRemapReferencesAndAbsorbCategoriesAliasesAndUsage() {
        Tag source = tag("t1", "Java", "c1");
        source.addAlias("jdk");
        source.setUsageCount(2);
        tagRepository.save(source);
        Tag target = tag("t2", "JVM", "c2");
        target.setUsageCount(5);
        tagRepository.save(target);
        when(tagReferencePort.remap("t1", "t2")).thenReturn(4L);

        var result = service.merge(new MergeTagCommand("t1", "t2"), OPERATOR_ID);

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
        TestIo.output("exception", TagMergeInvalidException.class.getSimpleName());
        assertThrows(TagMergeInvalidException.class, () -> service.merge(new MergeTagCommand("t1", "t1"), OPERATOR_ID));
    }

    @Test
    void merge_shouldRejectMissingSource() {
        tagRepository.save(tag("t2", "JVM", "c1"));

        TestIo.input("sourceId", "missing");
        TestIo.input("targetId", "t2");
        TestIo.output("exception", TagNotFoundException.class.getSimpleName());
        assertThrows(TagNotFoundException.class,
                () -> service.merge(new MergeTagCommand("missing", "t2"), OPERATOR_ID));
    }

    private PageResult<Tag> page(List<Tag> all, int page, int size, String keyword, TagCategoryId categoryId,
            TagDataScopeResult scope) {
        List<Tag> filtered = all.stream()
                .filter(tag -> keyword == null || keyword.isBlank() || tag.getName().contains(keyword))
                .filter(tag -> categoryId == null || tag.belongsToCategory(categoryId))
                .filter(tag -> scope.allowsTag(tag.getId().getValue(),
                        tag.getCategoryIds().stream().map(TagCategoryId::getValue).toList(), tag.getCreatedBy()))
                .toList();
        return new PageResult<>(filtered, filtered.size(), page, size);
    }

    private static class InMemoryTagCategoryRepository implements TagCategoryRepository {
        private final List<TagCategory> store = new ArrayList<>();

        public TagCategory save(TagCategory category) {
            store.removeIf(it -> it.getId().equals(category.getId()));
            store.add(category);
            return category;
        }

        public Optional<TagCategory> findById(TagCategoryId id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst();
        }

        public List<TagCategory> findAll() {
            return new ArrayList<>(store);
        }

        public boolean existsByNameAndIdNot(String name, TagCategoryId id) {
            return store.stream().anyMatch(it -> it.getName().equals(name) && (id == null || !id.equals(it.getId())));
        }

        public void deleteById(TagCategoryId id) {
            store.removeIf(it -> it.getId().equals(id));
        }

        @Override
        public PageResult<TagCategory> findPage(int page, int size, String keyword, Boolean selfOnly, String operatorId,
                Set<String> blackCategoryIds, Set<String> whiteCategoryIds) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'findPage'");
        }
    }

    private static class InMemoryTagRepository implements TagRepository {
        private final List<Tag> store = new ArrayList<>();

        public Tag save(Tag tag) {
            store.removeIf(it -> it.getId().equals(tag.getId()));
            store.add(tag);
            return tag;
        }

        public Optional<Tag> findById(TagId id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst();
        }

        public List<Tag> findAll() {
            return new ArrayList<>(store);
        }

        public List<Tag> findByCategoryId(TagCategoryId categoryId) {
            return store.stream().filter(it -> it.belongsToCategory(categoryId)).toList();
        }

        public boolean existsByNameAndIdNot(String name, TagId id) {
            return store.stream().anyMatch(it -> it.getName().equals(name) && (id == null || !id.equals(it.getId())));
        }

        public boolean existsBySlugAndIdNot(String slug, TagId id) {
            return store.stream().anyMatch(
                    it -> slug != null && slug.equals(it.getSlug()) && (id == null || !id.equals(it.getId())));
        }

        public boolean existsByAnyCategoryId(TagCategoryId categoryId) {
            return store.stream().anyMatch(it -> it.belongsToCategory(categoryId));
        }

        public Set<TagCategoryId> findCategoryIdsByTagId(TagId id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst().map(Tag::getCategoryIds)
                    .orElse(Set.of());
        }

        public boolean existsByAliasAndIdNot(String alias, TagId id) {
            return store.stream()
                    .anyMatch(it -> it.getAliases().contains(alias) && (id == null || !id.equals(it.getId())));
        }

        public Optional<Tag> findByAlias(String alias) {
            return store.stream().filter(it -> it.getAliases().contains(alias)).findFirst();
        }

        public Set<String> findAliasesByTagId(TagId id) {
            return store.stream().filter(it -> it.getId().equals(id)).findFirst().map(Tag::getAliases).orElse(Set.of());
        }

        public void updateUsageCount(TagId id, int usageCount) {
            store.stream().filter(it -> it.getId().equals(id)).findFirst()
                    .ifPresent(it -> it.setUsageCount(usageCount));
        }

        public void deleteById(TagId id) {
            store.removeIf(it -> it.getId().equals(id));
        }

        @Override
        public PageResult<Tag> findPage(int page, int size, String keyword, TagCategoryId categoryId, Boolean selfOnly,
                String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds, Set<String> blackTagIds,
                Set<String> whiteTagIds) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'findPage'");
        }

        @Override
        public List<Tag> findByIds(List<TagId> ids) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'findByIds'");
        }
    }

}
