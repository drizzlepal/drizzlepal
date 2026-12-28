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
import com.drizzlepal.domains.tag.application.dto.CreateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagDataScopeAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.service.TagCategoryAppService;
import com.drizzlepal.domains.tag.application.service.TagCategoryAppServiceImpl;
import com.drizzlepal.domains.tag.application.service.TagCategoryDomainAppService;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryDeleteNotAllowedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNameDuplicateExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.port.TagCachePortDomainPort;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TagCategoryAdminServiceImplTest {

    private static final String OPERATOR_ID = "user-1";

    private InMemoryTagCategoryRepository tagCategoryRepository;
    private InMemoryTagRepository tagRepository;
    private TagAuthorizationAppPort tagAuthorizationPort;
    private BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard;
    private TagCategoryAppService service;

    @BeforeEach
    void setUp() {
        tagCategoryRepository = new InMemoryTagCategoryRepository();
        tagRepository = new InMemoryTagRepository();
        tagAuthorizationPort = mock(TagAuthorizationAppPort.class);
        when(tagAuthorizationPort.resolveDataScope(any(), any())).thenReturn(TagDataScopeAppDto.all(OPERATOR_ID));
        builtInEntityDeleteGuard = mock(BuiltInEntityDeleteGuardAppPort.class);

        service = new TagCategoryAppServiceImpl(tagCategoryRepository, tagRepository,
                new TagCategoryDomainAppService(tagCategoryRepository), mock(TagCachePortDomainPort.class),
                mock(DomainLogger.class), tagAuthorizationPort, builtInEntityDeleteGuard);
    }

    @Test
    void create_shouldCreateCategory() {
        TagCategoryDomainAggregate parent = tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("root"), "Root", null, 0, null));
        var result = service.create(new CreateTagCategoryAppDto("Backend", parent.getId().getValue(), 1, "desc"),
                OPERATOR_ID);

        TestIo.input("name", "Backend");
        TestIo.input("parentId", "root");
        TestIo.output("categoryId", result.getId());
        assertNotNull(result.getId());
        assertEquals("Backend", result.getName());
    }

    @Test
    void findTree_shouldBuildHierarchy() {
        TagCategoryDomainAggregate root = new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("root"),
                "Root", null, 1, null);
        TagCategoryDomainAggregate child = new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("child"),
                "Child", new TagCategoryIdDomainValueObj("root"), 2, null);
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
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Backend", null, 1, null));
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
    void findTagTree_shouldKeepSelectedCategoriesWithAncestorsAndDescendants() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("root"), "系统内置", null, 1, null));
        tagCategoryRepository.save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("cat-perm"), "系统权限",
                new TagCategoryIdDomainValueObj("root"), 2, null));
        tagCategoryRepository.save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("cat-content"),
                "内容相关", new TagCategoryIdDomainValueObj("root"), 3, null));
        tagCategoryRepository.save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("cat-empty"),
                "消息队列", new TagCategoryIdDomainValueObj("cat-content"), 1, null));
        tagRepository.save(tag("t-api", "接口", "cat-perm"));
        tagRepository.save(tag("t-article", "文章", "cat-content"));

        var tree = service.findTagTree(OPERATOR_ID, List.of("cat-content"));

        TestIo.input("categoryIds", "cat-content");
        TestIo.output("rootCount", tree.size());
        TestIo.output("childNames", tree.get(0).getChildren().stream().map(n -> n.getName()).toList());
        assertEquals(1, tree.size());
        assertEquals("系统内置", tree.get(0).getName());
        assertEquals(1, tree.get(0).getChildren().size());
        var contentNode = tree.get(0).getChildren().get(0);
        assertEquals("内容相关", contentNode.getName());
        assertEquals(1, contentNode.getTags().size());
        assertEquals("文章", contentNode.getTags().get(0).getName());
        assertEquals(1, contentNode.getChildren().size());
        assertEquals("消息队列", contentNode.getChildren().get(0).getName());
    }

    @Test
    void findTagTree_shouldReturnFullTreeWhenCategoryIdsEmpty() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Backend", null, 1, null));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Frontend", null, 2, null));
        tagRepository.save(tag("t1", "Java", "c1"));
        tagRepository.save(tag("t2", "Vue", "c2"));

        var tree = service.findTagTree(OPERATOR_ID, List.of());

        TestIo.input("categoryIds", "[]");
        TestIo.output("rootCount", tree.size());
        assertEquals(2, tree.size());
    }

    @Test
    void delete_shouldRejectWhenCategoryHasTags() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Cat", null, 1, null));
        tagRepository.save(tag("t1", "TagDomainAggregate", "c1"));

        TestIo.input("categoryId", "c1");
        TestIo.output("exception", TagCategoryDeleteNotAllowedExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryDeleteNotAllowedExceptionDomainException.class,
                () -> service.delete("c1", OPERATOR_ID));
    }

    @Test
    void update_shouldModifyCategory() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("root"), "Root", null, 0, null));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Old", null, 1, null));

        var result = service.update(new UpdateTagCategoryAppDto("c1", "New", "root", 2, "updated"), OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.output("name", result.getName());
        assertEquals("New", result.getName());
        assertEquals(2, result.getSort());
    }

    @Test
    void create_shouldRejectDuplicateName() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Backend", null, 1, null));

        TestIo.input("name", "Backend");
        TestIo.output("exception", TagCategoryNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNameDuplicateExceptionDomainException.class,
                () -> service.create(new CreateTagCategoryAppDto("Backend", null, 2, null), OPERATOR_ID));
    }

    @Test
    void update_shouldRejectNameTakenByAnotherCategory() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Backend", null, 1, null));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Frontend", null, 2, null));

        TestIo.input("categoryId", "c2");
        TestIo.input("name", "Backend");
        TestIo.output("exception", TagCategoryNameDuplicateExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNameDuplicateExceptionDomainException.class,
                () -> service.update(new UpdateTagCategoryAppDto("c2", "Backend", null, 2, null), OPERATOR_ID));
    }

    @Test
    void update_shouldAllowKeepingOwnName() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("root"), "Root", null, 0, null));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Backend", null, 1, null));

        var result = service.update(new UpdateTagCategoryAppDto("c1", "Backend", "root", 1, "unchanged"), OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.input("name", "Backend");
        TestIo.output("name", result.getName());
        assertEquals("Backend", result.getName());
    }

    @Test
    void page_shouldFilterByKeyword() {
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Backend", null, 1, null));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Frontend", null, 2, null));

        var page = service.page(new Pageable(1, 10), "Back", OPERATOR_ID);

        TestIo.input("keyword", "Back");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Backend", page.getRecords().get(0).getName());
    }

    @Test
    void findTree_shouldFilterByCreatedByWhenSelfScope() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tag-categories.tree"))
                .thenReturn(new TagDataScopeAppDto(OPERATOR_ID, true, Set.of(), Set.of(), Set.of(), Set.of()));
        TagCategoryDomainAggregate mine = new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Mine",
                null, 1, null);
        TagCategoryDomainAggregate other = new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"),
                "Other", null, 2, null);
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
        TagCategoryDomainAggregate other = new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"),
                "Other", null, 1, null);
        other.setCreatedBy("user-2");
        tagCategoryRepository.save(other);
        doThrow(new AccessDeniedException("仅允许操作授权范围内的标签类别数据")).when(tagAuthorizationPort)
                .ensureTagCategoryInScope(OPERATOR_ID, "c1", "user-2", "api.admin.tag-categories.update");

        TestIo.input("categoryId", "c1");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class,
                () -> service.update(new UpdateTagCategoryAppDto("c1", "New", null, 2, null), OPERATOR_ID));
    }

    @Test
    void findTree_shouldFilterByCategoryWhitelist() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tag-categories.tree"))
                .thenReturn(new TagDataScopeAppDto(OPERATOR_ID, false, Set.of("c1"), Set.of(), Set.of(), Set.of()));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Mine", null, 1, null));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Other", null, 2, null));

        var tree = service.findTree(OPERATOR_ID);

        TestIo.input("categoryWhitelist", "c1");
        TestIo.output("rootCount", tree.size());
        assertEquals(1, tree.size());
        assertEquals("Mine", tree.get(0).getName());
    }

    @Test
    void findTree_shouldExcludeCategoryBlacklist() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tag-categories.tree"))
                .thenReturn(new TagDataScopeAppDto(OPERATOR_ID, false, Set.of(), Set.of("c1"), Set.of(), Set.of()));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"), "Mine", null, 1, null));
        tagCategoryRepository
                .save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c2"), "Other", null, 2, null));

        var tree = service.findTree(OPERATOR_ID);

        TestIo.input("categoryBlacklist", "c1");
        TestIo.output("rootCount", tree.size());
        assertEquals(1, tree.size());
        assertEquals("Other", tree.get(0).getName());
    }

    @Test
    void delete_shouldRejectBuiltInCategory() {
        TagCategoryDomainAggregate builtIn = new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"),
                "Cat", null, 1, null);
        builtIn.setBuiltIn(true);
        tagCategoryRepository.save(builtIn);
        doThrow(new PermissionDeniedException("无权访问资源: button.admin.builtin.delete",
                "button.admin.builtin.delete")).when(builtInEntityDeleteGuard).checkAccess();

        TestIo.input("categoryId", "c1");
        TestIo.output("exception", PermissionDeniedException.class.getSimpleName());
        assertThrows(PermissionDeniedException.class, () -> service.delete("c1", OPERATOR_ID));
    }

    @Test
    void delete_shouldAllowBuiltInCategoryWhenBuiltinDeleteGranted() {
        TagCategoryDomainAggregate builtIn = new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("c1"),
                "Cat", null, 1, null);
        builtIn.setBuiltIn(true);
        tagCategoryRepository.save(builtIn);
        doNothing().when(builtInEntityDeleteGuard).checkAccess();

        service.delete("c1", OPERATOR_ID);

        TestIo.input("categoryId", "c1");
        TestIo.output("deleted", true);
        assertEquals(0, tagCategoryRepository.findAll().size());
    }

    private static TagDomainAggregate tag(String id, String name, String... categoryIds) {
        Set<TagCategoryIdDomainValueObj> cats = new LinkedHashSet<>();
        for (String categoryId : categoryIds) {
            cats.add(new TagCategoryIdDomainValueObj(categoryId));
        }
        return new TagDomainAggregate(new TagIdDomainValueObj(id), name, null, "#111", null, cats);
    }

    private PageResult<TagCategoryDomainAggregate> page(List<TagCategoryDomainAggregate> all, int page, int size,
            String keyword, TagDataScopeAppDto scope) {
        List<TagCategoryDomainAggregate> filtered = all.stream()
                .filter(category -> keyword == null || keyword.isBlank() || category.getName().contains(keyword))
                .filter(category -> scope.allowsTagCategory(category.getId().getValue(), category.getCreatedBy()))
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
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'findByIds'");
        }
    }

}
