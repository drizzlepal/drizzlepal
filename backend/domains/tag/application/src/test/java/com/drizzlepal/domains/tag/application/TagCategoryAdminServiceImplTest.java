package com.drizzlepal.domains.tag.application;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminServiceImpl;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.service.TagCategoryDomainService;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryDeleteNotAllowedException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNameDuplicateException;
import com.drizzlepal.domains.tag.domain.exception.BuiltInEntityProtectedException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.port.TagCachePort;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TagCategoryAdminServiceImplTest {

    private static final String OPERATOR_ID = "user-1";

    private InMemoryTagCategoryRepository tagCategoryRepository;
    private InMemoryTagRepository tagRepository;
    private TagAuthorizationPort tagAuthorizationPort;
    private TagCategoryAdminService service;

    @BeforeEach
    void setUp() {
        tagCategoryRepository = new InMemoryTagCategoryRepository();
        tagRepository = new InMemoryTagRepository();
        tagAuthorizationPort = mock(TagAuthorizationPort.class);
        when(tagAuthorizationPort.resolveDataScope(any(), any())).thenReturn(TagDataScopeResult.all(OPERATOR_ID));

        service = new TagCategoryAdminServiceImpl(tagCategoryRepository, tagRepository,
                new TagCategoryDomainService(tagCategoryRepository), mock(TagCachePort.class), mock(DomainLogger.class),
                tagAuthorizationPort);
    }

    @Test
    void create_shouldCreateCategory() {
        var result = service.create(new CreateTagCategoryCommand("Backend", null, 1, "desc"), OPERATOR_ID);

        TestIo.input("name", "Backend");
        TestIo.output("categoryId", result.getId());
        assertNotNull(result.getId());
        assertEquals("Backend", result.getName());
    }

    @Test
    void findTree_shouldBuildHierarchy() {
        TagCategory root = new TagCategory(new TagCategoryId("root"), "Root", null, 1, null);
        TagCategory child = new TagCategory(new TagCategoryId("child"), "Child", new TagCategoryId("root"), 2, null);
        tagCategoryRepository.save(root);
        tagCategoryRepository.save(child);

        var tree = service.findTree(OPERATOR_ID);

        TestIo.output("rootCount", tree.size());
        TestIo.output("childCount", tree.get(0).getChildren().size());
        assertEquals(1, tree.size());
        assertEquals(1, tree.get(0).getChildren().size());
    }

    @Test
    void findTagTree_shouldAttachTagsToCategoryNodes() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));
        tagRepository.save(tag("t1", "Java", "c1"));

        var tree = service.findTagTree(OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.output("rootCount", tree.size());
        TestIo.output("tagCount", tree.get(0).getTags().size());
        assertEquals(1, tree.size());
        assertEquals(1, tree.get(0).getTags().size());
        assertEquals("Java", tree.get(0).getTags().get(0).getName());
    }

    @Test
    void findTagTree_shouldKeepOnlySelectedCategoriesAndAncestors() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("root"), "系统内置", null, 1, null));
        tagCategoryRepository
                .save(new TagCategory(new TagCategoryId("cat-perm"), "系统权限", new TagCategoryId("root"), 2, null));
        tagCategoryRepository
                .save(new TagCategory(new TagCategoryId("cat-content"), "内容相关", new TagCategoryId("root"), 3, null));
        tagRepository.save(tag("t-api", "接口", "cat-perm"));
        tagRepository.save(tag("t-article", "文章", "cat-content"));

        var tree = service.findTagTree(OPERATOR_ID, List.of("cat-content"));

        TestIo.input("categoryIds", "cat-content");
        TestIo.output("rootCount", tree.size());
        TestIo.output("childNames", tree.get(0).getChildren().stream().map(n -> n.getName()).toList());
        assertEquals(1, tree.size());
        assertEquals("系统内置", tree.get(0).getName());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals("内容相关", tree.get(0).getChildren().get(0).getName());
        assertEquals(1, tree.get(0).getChildren().get(0).getTags().size());
        assertEquals("文章", tree.get(0).getChildren().get(0).getTags().get(0).getName());
    }

    @Test
    void findTagTree_shouldReturnFullTreeWhenCategoryIdsEmpty() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Frontend", null, 2, null));
        tagRepository.save(tag("t1", "Java", "c1"));
        tagRepository.save(tag("t2", "Vue", "c2"));

        var tree = service.findTagTree(OPERATOR_ID, List.of());

        TestIo.input("categoryIds", "[]");
        TestIo.output("rootCount", tree.size());
        assertEquals(2, tree.size());
    }

    @Test
    void delete_shouldRejectWhenCategoryHasTags() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Cat", null, 1, null));
        tagRepository.save(tag("t1", "Tag", "c1"));

        TestIo.input("categoryId", "c1");
        TestIo.output("exception", TagCategoryDeleteNotAllowedException.class.getSimpleName());
        assertThrows(TagCategoryDeleteNotAllowedException.class, () -> service.delete("c1", OPERATOR_ID));
    }

    @Test
    void update_shouldModifyCategory() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Old", null, 1, null));

        var result = service.update(new UpdateTagCategoryCommand("c1", "New", null, 2, "updated"), OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.output("name", result.getName());
        assertEquals("New", result.getName());
        assertEquals(2, result.getSort());
    }

    @Test
    void create_shouldRejectDuplicateName() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));

        TestIo.input("name", "Backend");
        TestIo.output("exception", TagCategoryNameDuplicateException.class.getSimpleName());
        assertThrows(TagCategoryNameDuplicateException.class,
                () -> service.create(new CreateTagCategoryCommand("Backend", null, 2, null), OPERATOR_ID));
    }

    @Test
    void update_shouldRejectNameTakenByAnotherCategory() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Frontend", null, 2, null));

        TestIo.input("categoryId", "c2");
        TestIo.input("name", "Backend");
        TestIo.output("exception", TagCategoryNameDuplicateException.class.getSimpleName());
        assertThrows(TagCategoryNameDuplicateException.class,
                () -> service.update(new UpdateTagCategoryCommand("c2", "Backend", null, 2, null), OPERATOR_ID));
    }

    @Test
    void update_shouldAllowKeepingOwnName() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));

        var result = service.update(new UpdateTagCategoryCommand("c1", "Backend", null, 1, "unchanged"), OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.input("name", "Backend");
        TestIo.output("name", result.getName());
        assertEquals("Backend", result.getName());
    }

    @Test
    void page_shouldFilterByKeyword() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Frontend", null, 2, null));

        var page = service.page(new Pageable(1, 10), "Back", OPERATOR_ID);

        TestIo.input("keyword", "Back");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Backend", page.getRecords().get(0).getName());
    }

    @Test
    void create_shouldRejectWhenResourceNotGranted() {
        doThrow(new AccessDeniedException("无权访问资源: api.admin.tag-categories.create")).when(tagAuthorizationPort)
                .ensureResourceGranted(OPERATOR_ID, "api.admin.tag-categories.create");

        TestIo.input("resourceId", "api.admin.tag-categories.create");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class,
                () -> service.create(new CreateTagCategoryCommand("Backend", null, 1, null), OPERATOR_ID));
    }

    @Test
    void findTree_shouldFilterByCreatedByWhenSelfScope() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tag-categories.tree"))
                .thenReturn(new TagDataScopeResult(OPERATOR_ID, true, Set.of(), Set.of(), Set.of(), Set.of()));
        TagCategory mine = new TagCategory(new TagCategoryId("c1"), "Mine", null, 1, null);
        TagCategory other = new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null);
        mine.setCreatedBy(OPERATOR_ID);
        other.setCreatedBy("user-2");
        tagCategoryRepository.save(mine);
        tagCategoryRepository.save(other);

        var tree = service.findTree(OPERATOR_ID);

        TestIo.input("operatorId", OPERATOR_ID);
        TestIo.output("rootCount", tree.size());
        assertEquals(1, tree.size());
        assertEquals("Mine", tree.get(0).getName());
    }

    @Test
    void update_shouldRejectOtherUsersCategoryWhenSelfScope() {
        TagCategory other = new TagCategory(new TagCategoryId("c1"), "Other", null, 1, null);
        other.setCreatedBy("user-2");
        tagCategoryRepository.save(other);
        doThrow(new AccessDeniedException("仅允许操作授权范围内的标签类别数据")).when(tagAuthorizationPort)
                .ensureTagCategoryInScope(OPERATOR_ID, "c1", "user-2", "api.admin.tag-categories.update");

        TestIo.input("categoryId", "c1");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class,
                () -> service.update(new UpdateTagCategoryCommand("c1", "New", null, 2, null), OPERATOR_ID));
    }

    @Test
    void findTree_shouldFilterByCategoryWhitelist() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tag-categories.tree"))
                .thenReturn(new TagDataScopeResult(OPERATOR_ID, false, Set.of("c1"), Set.of(), Set.of(), Set.of()));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Mine", null, 1, null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));

        var tree = service.findTree(OPERATOR_ID);

        TestIo.input("categoryWhitelist", "c1");
        TestIo.output("rootCount", tree.size());
        assertEquals(1, tree.size());
        assertEquals("Mine", tree.get(0).getName());
    }

    @Test
    void findTree_shouldExcludeCategoryBlacklist() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tag-categories.tree"))
                .thenReturn(new TagDataScopeResult(OPERATOR_ID, false, Set.of(), Set.of("c1"), Set.of(), Set.of()));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Mine", null, 1, null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));

        var tree = service.findTree(OPERATOR_ID);

        TestIo.input("categoryBlacklist", "c1");
        TestIo.output("rootCount", tree.size());
        assertEquals(1, tree.size());
        assertEquals("Other", tree.get(0).getName());
    }

    @Test
    void delete_shouldRejectBuiltInCategory() {
        TagCategory builtIn = new TagCategory(new TagCategoryId("c1"), "Cat", null, 1, null);
        builtIn.setBuiltIn(true);
        tagCategoryRepository.save(builtIn);

        TestIo.input("categoryId", "c1");
        TestIo.output("exception", BuiltInEntityProtectedException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedException.class, () -> service.delete("c1", OPERATOR_ID));
    }

    @Test
    void delete_shouldAllowBuiltInCategoryWhenBuiltinDeleteGranted() {
        TagCategory builtIn = new TagCategory(new TagCategoryId("c1"), "Cat", null, 1, null);
        builtIn.setBuiltIn(true);
        tagCategoryRepository.save(builtIn);
        when(tagAuthorizationPort.isResourceGranted(OPERATOR_ID, "button.admin.builtin.delete")).thenReturn(true);

        service.delete("c1", OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        assertEquals(0, tagCategoryRepository.findAll().size());
    }

    private static Tag tag(String id, String name, String... categoryIds) {
        Set<TagCategoryId> cats = new LinkedHashSet<>();
        for (String categoryId : categoryIds) {
            cats.add(new TagCategoryId(categoryId));
        }
        return new Tag(new TagId(id), name, null, "#111", null, cats);
    }

    private PageResult<TagCategory> page(List<TagCategory> all, int page, int size, String keyword,
            TagDataScopeResult scope) {
        List<TagCategory> filtered = all.stream()
                .filter(category -> keyword == null || keyword.isBlank() || category.getName().contains(keyword))
                .filter(category -> scope.allowsTagCategory(category.getId().getValue(), category.getCreatedBy()))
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
