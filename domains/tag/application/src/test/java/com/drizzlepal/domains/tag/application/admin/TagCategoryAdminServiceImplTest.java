package com.drizzlepal.domains.tag.application.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.application.query.TagCategoryQuery;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryDeleteNotAllowedException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNameDuplicateException;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.domain.service.TagCategoryDomainService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class TagCategoryAdminServiceImplTest {

    private InMemoryTagCategoryRepository tagCategoryRepository;
    private InMemoryTagRepository tagRepository;
    private TagCategoryAdminService service;

    @BeforeEach
    void setUp() {
        tagCategoryRepository = new InMemoryTagCategoryRepository();
        tagRepository = new InMemoryTagRepository();
        service = new TagCategoryAdminServiceImpl(tagCategoryRepository, tagRepository,
                new TagCategoryDomainService(tagCategoryRepository), new TagCategoryQuery() {
                    @Override
                    public PageResult<TagCategory> findPage(int page, int size, String keyword) {
                        return page(tagCategoryRepository.findAll(), page, size, keyword);
                    }

                    @Override
                    public TagCategory findById(TagCategoryId id) {
                        return tagCategoryRepository.findById(id).orElse(null);
                    }
                }, mock(DomainLogger.class));
    }

    @Test
    void create_shouldCreateCategory() {
        var result = service.create(new CreateTagCategoryCommand("Backend", null, 1, "desc"));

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

        var tree = service.findTree();

        TestIo.output("rootCount", tree.size());
        TestIo.output("childCount", tree.get(0).getChildren().size());
        assertEquals(1, tree.size());
        assertEquals(1, tree.get(0).getChildren().size());
    }

    @Test
    void findTagTree_shouldAttachTagsToCategoryNodes() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));
        tagRepository.save(new Tag(new TagId("t1"), "Java", new TagCategoryId("c1"), "#fff000", "java desc"));

        var tree = service.findTagTree();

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
        assertThrows(TagCategoryDeleteNotAllowedException.class, () -> service.delete("c1"));
    }

    @Test
    void update_shouldModifyCategory() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Old", null, 1, null));

        var result = service.update(new UpdateTagCategoryCommand("c1", "New", null, 2, "updated"));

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
                () -> service.create(new CreateTagCategoryCommand("Backend", null, 2, null)));
    }

    @Test
    void update_shouldRejectNameTakenByAnotherCategory() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Frontend", null, 2, null));

        TestIo.input("categoryId", "c2");
        TestIo.input("name", "Backend");
        TestIo.output("exception", TagCategoryNameDuplicateException.class.getSimpleName());
        assertThrows(TagCategoryNameDuplicateException.class,
                () -> service.update(new UpdateTagCategoryCommand("c2", "Backend", null, 2, null)));
    }

    @Test
    void update_shouldAllowKeepingOwnName() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));

        var result = service.update(new UpdateTagCategoryCommand("c1", "Backend", null, 1, "unchanged"));

        TestIo.input("categoryId", "c1");
        TestIo.input("name", "Backend");
        TestIo.output("name", result.getName());
        assertEquals("Backend", result.getName());
    }

    @Test
    void page_shouldFilterByKeyword() {
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c1"), "Backend", null, 1, null));
        tagCategoryRepository.save(new TagCategory(new TagCategoryId("c2"), "Frontend", null, 2, null));

        var page = service.page(new Pageable(1, 10), "Back");

        TestIo.input("keyword", "Back");
        TestIo.output("total", page.getTotal());
        assertEquals(1, page.getTotal());
        assertEquals("Backend", page.getRecords().get(0).getName());
    }

    private PageResult<TagCategory> page(List<TagCategory> all, int page, int size, String keyword) {
        List<TagCategory> filtered = all.stream()
                .filter(category -> keyword == null || keyword.isBlank() || category.getName().contains(keyword))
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
