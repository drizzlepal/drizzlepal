package com.drizzlepal.domains.tag.application.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.application.query.TagCategoryQuery;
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
import com.drizzlepal.domains.tag.domain.service.TagCategoryDomainService;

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
                new TagCategoryDomainService(tagCategoryRepository), new TagCategoryQuery() {
                    @Override
                    public PageResult<TagCategory> findPage(int page, int size, String keyword,
                            TagDataScopeResult scope) {
                        return page(tagCategoryRepository.findAll(), page, size, keyword, scope);
                    }

                    @Override
                    public TagCategory findById(TagCategoryId id) {
                        return tagCategoryRepository.findById(id).orElse(null);
                    }
                }, mock(TagCachePort.class), mock(DomainLogger.class), tagAuthorizationPort);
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
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#fff000", "java desc"));

        var tree = service.findTagTree(OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.output("rootCount", tree.size());
        TestIo.output("tagCount", tree.get(0).getTags().size());
        assertEquals(1, tree.size());
        assertEquals(1, tree.get(0).getTags().size());
        assertEquals("Java", tree.get(0).getTags().get(0).getName());
        assertEquals("java desc", tree.get(0).getTags().get(0).getDescription());
    }

    @Test
    void delete_shouldRejectWhenCategoryHasTags() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Cat", null, 1, null));
        tagRepository.save(new Tag(new TagId("t1"), "Tag", new TagCategoryId("c1"), "#fff", null));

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
            return store.stream().filter(it -> categoryId.equals(it.getCategoryId())).toList();
        }

        public boolean existsByNameAndCategoryIdAndIdNot(String name, TagCategoryId categoryId, TagId id) {
            return store.stream().anyMatch(it -> it.getName().equals(name) && categoryId.equals(it.getCategoryId())
                    && (id == null || !id.equals(it.getId())));
        }

        public void deleteById(TagId id) {
            store.removeIf(it -> it.getId().equals(id));
        }
    }

}
