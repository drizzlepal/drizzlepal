package com.drizzlepal.domains.tag.application;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.tag.application.service.TagCategoryDomainAppService;
import com.drizzlepal.domains.tag.domain.exception.InvalidTagCategoryTreeException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryDomainServiceTest {

    @Test
    void validateParent_shouldRejectSelfParent() {
        TagCategoryDomainAppService service = new TagCategoryDomainAppService(new InMemoryTagCategoryRepository());

        TestIo.input("categoryId", "c1");
        TestIo.input("parentId", "c1");
        TestIo.output("exception", InvalidTagCategoryTreeException.class.getSimpleName());
        assertThrows(InvalidTagCategoryTreeException.class,
                () -> service.validateParent(new TagCategoryId("c1"), new TagCategoryId("c1")));
    }

    @Test
    void validateParent_shouldRejectCycle() {
        InMemoryTagCategoryRepository repository = new InMemoryTagCategoryRepository();
        repository.save(new TagCategory(new TagCategoryId("root"), "Root", null, 1, null));
        repository.save(new TagCategory(new TagCategoryId("child"), "Child", new TagCategoryId("root"), 1, null));
        TagCategoryDomainAppService service = new TagCategoryDomainAppService(repository);

        TestIo.input("categoryId", "root");
        TestIo.input("parentId", "child");
        TestIo.output("exception", InvalidTagCategoryTreeException.class.getSimpleName());
        assertThrows(InvalidTagCategoryTreeException.class,
                () -> service.validateParent(new TagCategoryId("root"), new TagCategoryId("child")));
    }

    @Test
    void validateParent_shouldAllowValidParent() {
        InMemoryTagCategoryRepository repository = new InMemoryTagCategoryRepository();
        repository.save(new TagCategory(new TagCategoryId("root"), "Root", null, 1, null));
        TagCategoryDomainAppService service = new TagCategoryDomainAppService(repository);

        TestIo.input("categoryId", "child");
        TestIo.input("parentId", "root");
        TestIo.output("result", "ok");
        assertDoesNotThrow(() -> service.validateParent(new TagCategoryId("child"), new TagCategoryId("root")));
    }

    private static class InMemoryTagCategoryRepository implements TagCategoryRepository {

        private final Map<TagCategoryId, TagCategory> store = new HashMap<>();

        @Override
        public TagCategory save(TagCategory category) {
            store.put(category.getId(), category);
            return category;
        }

        @Override
        public Optional<TagCategory> findById(TagCategoryId id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<TagCategory> findAll() {
            return store.values().stream().toList();
        }

        @Override
        public boolean existsByNameAndIdNot(String name, TagCategoryId id) {
            return store.values().stream().anyMatch(
                    category -> name.equals(category.getName()) && (id == null || !id.equals(category.getId())));
        }

        @Override
        public void deleteById(TagCategoryId id) {
            store.remove(id);
        }

        @Override
        public PageResult<TagCategory> findPage(int page, int size, String keyword, Boolean selfOnly, String operatorId,
                Set<String> blackCategoryIds, Set<String> whiteCategoryIds) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'findPage'");
        }

    }

}
