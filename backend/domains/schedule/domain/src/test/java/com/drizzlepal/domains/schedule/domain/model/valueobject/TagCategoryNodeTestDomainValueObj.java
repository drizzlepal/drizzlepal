package com.drizzlepal.domains.schedule.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryNodeTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "标签一", List.of("cat-1"), "#FF0000", "描述");
        TagCategoryNodeDomainValueObj child = new TagCategoryNodeDomainValueObj("child-1", "子类别", "cat-1", 2, null,
                List.of(), List.of(tag));
        TagCategoryNodeDomainValueObj node = new TagCategoryNodeDomainValueObj("cat-1", "根类别", null, 1, "根描述",
                List.of(child), List.of(tag));
        TestIo.input("id", "cat-1");
        TestIo.output("name", node.getName());
        assertEquals("cat-1", node.getId());
        assertEquals("根类别", node.getName());
        assertNull(node.getParentId());
        assertEquals(1, node.getSort());
        assertEquals("根描述", node.getDescription());
        assertEquals(1, node.getChildren().size());
        assertEquals("child-1", node.getChildren().get(0).getId());
        assertEquals(1, node.getTags().size());
        assertEquals("tag-1", node.getTags().get(0).getId());
    }

    @Test
    void shouldSupportNullChildrenAndTags() {
        TagCategoryNodeDomainValueObj node = new TagCategoryNodeDomainValueObj("cat-2", "类别", null, 0, null, null,
                null);
        TestIo.input("id", "cat-2");
        TestIo.output("sort", node.getSort());
        assertNull(node.getChildren());
        assertNull(node.getTags());
    }

}
