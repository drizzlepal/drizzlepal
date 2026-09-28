package com.drizzlepal.domains.tag.application.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.authorization.TagDataScopeResult;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.application.query.TagQuery;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateException;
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
    private TagAdminService service;

    @BeforeEach
    void setUp() {
        tagRepository = new InMemoryTagRepository();
        tagCategoryRepository = new InMemoryTagCategoryRepository();
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Category", null, 1, null));
        tagAuthorizationPort = mock(TagAuthorizationPort.class);
        when(tagAuthorizationPort.resolveDataScope(any(), any())).thenReturn(TagDataScopeResult.all(OPERATOR_ID));
        service = new TagAdminServiceImpl(tagRepository, tagCategoryRepository, new TagQuery() {
            @Override
            public PageResult<Tag> findPage(int page, int size, String keyword, TagCategoryId categoryId,
                    TagDataScopeResult scope) {
                return page(tagRepository.findAll(), page, size, keyword, categoryId, scope);
            }

            @Override
            public Tag findById(TagId id) {
                return tagRepository.findById(id).orElse(null);
            }

            @Override
            public List<Tag> findByIds(List<TagId> ids) {
                return tagRepository.findAll().stream().filter(tag -> ids.contains(tag.getId())).toList();
            }
        }, mock(TagCachePort.class), mock(DomainLogger.class), tagAuthorizationPort);
    }

    @Test
    void create_shouldCreateTag() {
        var result = service.create(new CreateTagCommand("Java", "c1", "#fff000", "language"), OPERATOR_ID);

        TestIo.input("name", "Java");
        TestIo.output("tagId", result.getId());
        assertEquals("Java", result.getName());
        assertEquals("c1", result.getCategoryId());
    }

    @Test
    void update_shouldModifyTag() {
        tagRepository.save(new Tag(new TagId("t1"), "Old", new TagCategoryId("c1"), "#000", null));

        var result = service.update(new UpdateTagCommand("t1", "New", "c1", "#111", "updated"), OPERATOR_ID);

        TestIo.input("tagId", "t1");
        TestIo.output("name", result.getName());
        assertEquals("New", result.getName());
    }

    @Test
    void page_shouldFilterByCategory() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));
        tagRepository.save(new Tag(new TagId("t2"), "Ops", new TagCategoryId("c2"), "#222", null));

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
        assertThrows(TagCategoryNotFoundException.class,
                () -> service.create(new CreateTagCommand("Java", "missing", "#fff", null), OPERATOR_ID));
    }

    @Test
    void create_shouldRejectDuplicateNameInCategory() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));

        TestIo.input("name", "Java");
        TestIo.input("categoryId", "c1");
        TestIo.output("exception", TagNameDuplicateException.class.getSimpleName());
        assertThrows(TagNameDuplicateException.class,
                () -> service.create(new CreateTagCommand("Java", "c1", "#222", null), OPERATOR_ID));
    }

    @Test
    void update_shouldRejectNameTakenInSameCategory() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagRepository.save(new Tag(new TagId("t2"), "Ops", new TagCategoryId("c1"), "#222", null));

        TestIo.input("tagId", "t2");
        TestIo.input("name", "Java");
        TestIo.output("exception", TagNameDuplicateException.class.getSimpleName());
        assertThrows(TagNameDuplicateException.class,
                () -> service.update(new UpdateTagCommand("t2", "Java", "c1", "#222", null), OPERATOR_ID));
    }

    @Test
    void update_shouldAllowKeepingOwnName() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));

        var result = service.update(new UpdateTagCommand("t1", "Java", "c1", "#111", null), OPERATOR_ID);

        TestIo.input("tagId", "t1");
        TestIo.input("name", "Java");
        TestIo.output("name", result.getName());
        assertEquals("Java", result.getName());
    }

    @Test
    void create_shouldAllowSameNameInDifferentCategory() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));

        var result = service.create(new CreateTagCommand("Java", "c2", "#111", null), OPERATOR_ID);

        TestIo.input("categoryId", "c2");
        TestIo.output("name", result.getName());
        assertEquals("Java", result.getName());
    }

    @Test
    void findByIds_shouldReturnMatchingTags() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagRepository.save(new Tag(new TagId("t2"), "Ops", new TagCategoryId("c1"), "#222", null));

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
        assertThrows(AccessDeniedException.class,
                () -> service.create(new CreateTagCommand("Java", "c1", "#fff", null), OPERATOR_ID));
    }

    @Test
    void page_shouldFilterByCreatedByWhenSelfScope() {
        when(tagAuthorizationPort.resolveDataScope(OPERATOR_ID, "api.admin.tags.page"))
                .thenReturn(new TagDataScopeResult(OPERATOR_ID, true, Set.of(), Set.of(), Set.of(), Set.of()));
        Tag mine = new Tag(new TagId("t1"), "Mine", new TagCategoryId("c1"), "#111", null);
        Tag other = new Tag(new TagId("t2"), "Other", new TagCategoryId("c1"), "#222", null);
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
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));
        tagRepository.save(new Tag(new TagId("t2"), "Ops", new TagCategoryId("c2"), "#222", null));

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
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));
        tagRepository.save(new Tag(new TagId("t2"), "Ops", new TagCategoryId("c2"), "#222", null));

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
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagRepository.save(new Tag(new TagId("t2"), "Go", new TagCategoryId("c1"), "#222", null));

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
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));

        var page = service.page(new Pageable(1, 10), null, null, OPERATOR_ID);

        TestIo.input("categoryWhitelist", "c1");
        TestIo.input("categoryBlacklist", "c1");
        TestIo.output("total", page.getTotal());
        assertEquals(0, page.getTotal());
    }

    @Test
    void update_shouldRejectOtherUsersTagWhenSelfScope() {
        Tag other = new Tag(new TagId("t1"), "Other", new TagCategoryId("c1"), "#111", null);
        other.setCreatedBy("user-2");
        tagRepository.save(other);
        doThrow(new AccessDeniedException("仅允许操作授权范围内的标签数据")).when(tagAuthorizationPort).ensureTagInScope(OPERATOR_ID,
                "t1", "c1", "user-2", "api.admin.tags.update");

        TestIo.input("tagId", "t1");
        TestIo.output("exception", AccessDeniedException.class.getSimpleName());
        assertThrows(AccessDeniedException.class,
                () -> service.update(new UpdateTagCommand("t1", "New", "c1", "#222", null), OPERATOR_ID));
    }

    @Test
    void delete_shouldRejectBuiltInTag() {
        Tag builtIn = new Tag(new TagId("t1"), "接口", new TagCategoryId("c1"), "#111", null);
        builtIn.setBuiltIn(true);
        tagRepository.save(builtIn);

        TestIo.input("tagId", "t1");
        TestIo.output("exception", BuiltInEntityProtectedException.class.getSimpleName());
        assertThrows(BuiltInEntityProtectedException.class, () -> service.delete("t1", OPERATOR_ID));
    }

    @Test
    void delete_shouldAllowBuiltInTagWhenBuiltinDeleteGranted() {
        Tag builtIn = new Tag(new TagId("t1"), "接口", new TagCategoryId("c1"), "#111", null);
        builtIn.setBuiltIn(true);
        tagRepository.save(builtIn);
        when(tagAuthorizationPort.isResourceGranted(OPERATOR_ID, "button.admin.builtin.delete")).thenReturn(true);

        service.delete("t1", OPERATOR_ID);

        TestIo.input("tagId", "t1");
        TestIo.input("builtinDeleteGranted", true);
        TestIo.output("deleted", true);
        assertEquals(0, tagRepository.findAll().size());
    }

    private PageResult<Tag> page(List<Tag> all, int page, int size, String keyword, TagCategoryId categoryId,
            TagDataScopeResult scope) {
        List<Tag> filtered = all.stream()
                .filter(tag -> keyword == null || keyword.isBlank() || tag.getName().contains(keyword))
                .filter(tag -> categoryId == null || categoryId.equals(tag.getCategoryId())).filter(tag -> scope
                        .allowsTag(tag.getId().getValue(), tag.getCategoryId().getValue(), tag.getCreatedBy()))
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
