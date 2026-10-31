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
import com.drizzlepal.domains.tag.domain.exception.InvalidTagCategoryTreeExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryDomainServiceTest {

    @Test
    void validateParent_shouldRejectSelfParent() {
        TagCategoryDomainAppService service = new TagCategoryDomainAppService(new InMemoryTagCategoryRepository());

        TestIo.input("categoryId", "c1");
        TestIo.input("parentId", "c1");
        TestIo.output("exception", InvalidTagCategoryTreeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidTagCategoryTreeExceptionDomainException.class, () -> service
                .validateParent(new TagCategoryIdDomainValueObj("c1"), new TagCategoryIdDomainValueObj("c1")));
    }

    @Test
    void validateParent_shouldRejectCycle() {
        InMemoryTagCategoryRepository repository = new InMemoryTagCategoryRepository();
        repository.save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("root"), "Root", null, 1, null));
        repository.save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("child"), "Child",
                new TagCategoryIdDomainValueObj("root"), 1, null));
        TagCategoryDomainAppService service = new TagCategoryDomainAppService(repository);

        TestIo.input("categoryId", "root");
        TestIo.input("parentId", "child");
        TestIo.output("exception", InvalidTagCategoryTreeExceptionDomainException.class.getSimpleName());
        assertThrows(InvalidTagCategoryTreeExceptionDomainException.class, () -> service
                .validateParent(new TagCategoryIdDomainValueObj("root"), new TagCategoryIdDomainValueObj("child")));
    }

    @Test
    void validateParent_shouldAllowValidParent() {
        InMemoryTagCategoryRepository repository = new InMemoryTagCategoryRepository();
        repository.save(new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj("root"), "Root", null, 1, null));
        TagCategoryDomainAppService service = new TagCategoryDomainAppService(repository);

        TestIo.input("categoryId", "child");
        TestIo.input("parentId", "root");
        TestIo.output("result", "ok");
        assertDoesNotThrow(() -> service.validateParent(new TagCategoryIdDomainValueObj("child"),
                new TagCategoryIdDomainValueObj("root")));
    }

    private static class InMemoryTagCategoryRepository implements TagCategoryRepositoryDomainRepository {

        private final Map<TagCategoryIdDomainValueObj, TagCategoryDomainAggregate> store = new HashMap<>();

        @Override
        public TagCategoryDomainAggregate save(TagCategoryDomainAggregate category) {
            store.put(category.getId(), category);
            return category;
        }

        @Override
        public Optional<TagCategoryDomainAggregate> findById(TagCategoryIdDomainValueObj id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<TagCategoryDomainAggregate> findAll() {
            return store.values().stream().toList();
        }

        @Override
        public boolean existsByNameAndIdNot(String name, TagCategoryIdDomainValueObj id) {
            return store.values().stream().anyMatch(
                    category -> name.equals(category.getName()) && (id == null || !id.equals(category.getId())));
        }

        @Override
        public void deleteById(TagCategoryIdDomainValueObj id) {
            store.remove(id);
        }

        @Override
        public PageResult<TagCategoryDomainAggregate> findPage(int page, int size, String keyword, Boolean selfOnly,
                String operatorId, Set<String> blackCategoryIds, Set<String> whiteCategoryIds) {
            // TODO Auto-generated method stub
            throw new UnsupportedOperationException("Unimplemented method 'findPage'");
        }

    }

}
