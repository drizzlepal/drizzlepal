package com.drizzlepal.domains.content.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 标签类别树节点值对象测试：覆盖构造取值（含根节点 parentId 为 null 与子节点/标签列表）。
 */
class TagCategoryNodeTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldReturnAllFieldsForRootNode() {
        TagCategoryNodeDomainValueObj child = new TagCategoryNodeDomainValueObj("cat-2", "子类别", "cat-1", 1, "子描述",
                List.of(), List.of());
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "标签一", List.of("cat-1"), null, null);
        TagCategoryNodeDomainValueObj node = new TagCategoryNodeDomainValueObj("cat-1", "根类别", null, 0, "根描述",
                List.of(child), List.of(tag));
        TestIo.input("id", "cat-1");
        TestIo.input("parentId", (Object) null);
        TestIo.output("parentId", node.getParentId());
        TestIo.output("sort", node.getSort());
        TestIo.output("childCount", node.getChildren().size());
        TestIo.output("tagCount", node.getTags().size());
        assertEquals("cat-1", node.getId());
        assertEquals("根类别", node.getName());
        assertNull(node.getParentId());
        assertEquals(0, node.getSort());
        assertEquals("根描述", node.getDescription());
        assertEquals(1, node.getChildren().size());
        assertSame(child, node.getChildren().get(0));
        assertEquals(1, node.getTags().size());
        assertSame(tag, node.getTags().get(0));
    }

    @Test
    void shouldReturnAllFieldsForLeafNode() {
        TagCategoryNodeDomainValueObj node = new TagCategoryNodeDomainValueObj("cat-3", "叶子类别", "cat-1", 9, null,
                null, null);
        TestIo.input("id", "cat-3");
        TestIo.output("parentId", node.getParentId());
        TestIo.output("sort", node.getSort());
        TestIo.output("description", String.valueOf(node.getDescription()));
        assertEquals("cat-1", node.getParentId());
        assertEquals(9, node.getSort());
        assertNull(node.getDescription());
        assertNull(node.getChildren());
        assertNull(node.getTags());
    }

}
