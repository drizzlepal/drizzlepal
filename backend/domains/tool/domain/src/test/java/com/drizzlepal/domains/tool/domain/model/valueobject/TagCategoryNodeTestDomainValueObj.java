package com.drizzlepal.domains.tool.domain.model.valueobject;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TagCategoryNodeTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructWithChildrenAndTags() {
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "Java", null, null, null);
        TestIo.input("id", "cat-1");
        TagCategoryNodeDomainValueObj node = new TagCategoryNodeDomainValueObj("cat-1", "开发语言", null, 1, "类别描述",
                List.of(), List.of(tag));
        TestIo.output("name", node.getName());
        assertEquals("cat-1", node.getId());
        assertEquals("开发语言", node.getName());
        assertNull(node.getParentId());
        assertEquals(1, node.getSort());
        assertEquals("类别描述", node.getDescription());
        assertEquals(1, node.getTags().size());
        assertEquals("tag-1", node.getTags().get(0).getId());
        assertTrue(node.getChildren().isEmpty());
    }

    @Test
    void shouldDefaultChildrenAndTagsToEmptyWhenNull() {
        TestIo.input("children", (Object) null);
        TagCategoryNodeDomainValueObj node = new TagCategoryNodeDomainValueObj("cat-2", "工具", "cat-1", 2, null, null,
                null);
        TestIo.output("childrenSize", node.getChildren().size());
        assertTrue(node.getChildren().isEmpty());
        assertTrue(node.getTags().isEmpty());
    }

    @Test
    void shouldExposeUnmodifiableCopiesOfChildrenAndTags() {
        List<TagCategoryNodeDomainValueObj> children = new ArrayList<>();
        List<TagInfoDomainValueObj> tags = new ArrayList<>();
        tags.add(new TagInfoDomainValueObj("tag-2", "Java", null, null, null));
        TestIo.input("children", "empty-list");
        TagCategoryNodeDomainValueObj node = new TagCategoryNodeDomainValueObj("cat-3", "前端", null, 0, null, children,
                tags);
        children.add(new TagCategoryNodeDomainValueObj("cat-9", "子类", "cat-3", 0, null, null, null));
        tags.add(new TagInfoDomainValueObj("tag-9", "追加", null, null, null));
        TestIo.output("tagsSize", node.getTags().size());
        assertTrue(node.getChildren().isEmpty());
        assertEquals(1, node.getTags().size());
        assertThrows(UnsupportedOperationException.class,
                () -> node.getChildren().add(new TagCategoryNodeDomainValueObj("cat-8", "hack", "cat-3", 0, null, null,
                        null)));
        assertThrows(UnsupportedOperationException.class,
                () -> node.getTags().add(new TagInfoDomainValueObj("tag-8", "hack", null, null, null)));
    }

}
