package com.drizzlepal.domains.tag.application.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCommand;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.application.query.TagQuery;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotFoundException;
import com.drizzlepal.domains.tag.domain.exception.TagNameDuplicateException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class TagAdminServiceImplTest {

    private InMemoryTagRepository tagRepository;
    private InMemoryTagCategoryRepository tagCategoryRepository;
    private TagAdminService service;

    @BeforeEach
    void setUp() {
        tagRepository = new InMemoryTagRepository();
        tagCategoryRepository = new InMemoryTagCategoryRepository();
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Category", null, 1, null));
        service = new TagAdminServiceImpl(tagRepository, tagCategoryRepository, new TagQuery() {
            @Override
            public PageResult<Tag> findPage(int page, int size, String keyword, TagCategoryId categoryId) {
                return page(tagRepository.findAll(), page, size, keyword, categoryId);
            }

            @Override
            public Tag findById(TagId id) {
                return tagRepository.findById(id).orElse(null);
            }

            @Override
            public List<Tag> findByIds(List<TagId> ids) {
                return tagRepository.findAll().stream().filter(tag -> ids.contains(tag.getId())).toList();
            }
        }, mock(DomainLogger.class));
    }

    @Test
    void create_shouldCreateTag() {
        var result = service.create(new CreateTagCommand("Java", "c1", "#fff000", "language"));

        TestIo.input("name", "Java");
        TestIo.output("tagId", result.getId());
        assertEquals("Java", result.getName());
        assertEquals("c1", result.getCategoryId());
    }

    @Test
    void update_shouldModifyTag() {
        tagRepository.save(new Tag(new TagId("t1"), "Old", new TagCategoryId("c1"), "#000", null));

        var result = service.update(new UpdateTagCommand("t1", "New", "c1", "#111", "updated"));

        TestIo.input("tagId", "t1");
        TestIo.output("name", result.getName());
        assertEquals("New", result.getName());
    }

    @Test
    void page_shouldFilterByCategory() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));
        tagRepository.save(new Tag(new TagId("t2"), "Ops", new TagCategoryId("c2"), "#222", null));

        var page = service.page(new Pageable(1, 10), null, "c1");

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
                () -> service.create(new CreateTagCommand("Java", "missing", "#fff", null)));
    }

    @Test
    void create_shouldRejectDuplicateNameInCategory() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));

        TestIo.input("name", "Java");
        TestIo.input("categoryId", "c1");
        TestIo.output("exception", TagNameDuplicateException.class.getSimpleName());
        assertThrows(TagNameDuplicateException.class,
                () -> service.create(new CreateTagCommand("Java", "c1", "#222", null)));
    }

    @Test
    void update_shouldRejectNameTakenInSameCategory() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagRepository.save(new Tag(new TagId("t2"), "Ops", new TagCategoryId("c1"), "#222", null));

        TestIo.input("tagId", "t2");
        TestIo.input("name", "Java");
        TestIo.output("exception", TagNameDuplicateException.class.getSimpleName());
        assertThrows(TagNameDuplicateException.class,
                () -> service.update(new UpdateTagCommand("t2", "Java", "c1", "#222", null)));
    }

    @Test
    void update_shouldAllowKeepingOwnName() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));

        var result = service.update(new UpdateTagCommand("t1", "Java", "c1", "#111", null));

        TestIo.input("tagId", "t1");
        TestIo.input("name", "Java");
        TestIo.output("name", result.getName());
        assertEquals("Java", result.getName());
    }

    @Test
    void create_shouldAllowSameNameInDifferentCategory() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Other", null, 2, null));

        var result = service.create(new CreateTagCommand("Java", "c2", "#111", null));

        TestIo.input("categoryId", "c2");
        TestIo.output("name", result.getName());
        assertEquals("Java", result.getName());
    }

    @Test
    void findByIds_shouldReturnMatchingTags() {
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#111", null));
        tagRepository.save(new Tag(new TagId("t2"), "Ops", new TagCategoryId("c1"), "#222", null));

        var result = service.findByIds(List.of("t1", "t2", "missing"));

        TestIo.input("tagIds", "t1,t2,missing");
        TestIo.output("count", result.size());
        assertEquals(2, result.size());
    }

    private PageResult<Tag> page(List<Tag> all, int page, int size, String keyword, TagCategoryId categoryId) {
        List<Tag> filtered = all.stream()
                .filter(tag -> keyword == null || keyword.isBlank() || tag.getName().contains(keyword))
                .filter(tag -> categoryId == null || categoryId.equals(tag.getCategoryId())).toList();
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
