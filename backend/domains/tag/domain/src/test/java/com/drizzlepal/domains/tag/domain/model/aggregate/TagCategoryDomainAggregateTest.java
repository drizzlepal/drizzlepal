package com.drizzlepal.domains.tag.domain.model.aggregate;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.tag.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TagCategoryDomainAggregateTest implements DomainAggregate {

    private TagCategoryDomainAggregate newCategory(String idValue, String parentIdValue) {
        return new TagCategoryDomainAggregate(new TagCategoryIdDomainValueObj(idValue), "开发", parentIdValue == null
                ? null : new TagCategoryIdDomainValueObj(parentIdValue), 1, "开发类标签");
    }

    @Test
    void shouldConstructAndExposeGetters() {
        TestIo.input("id", "cat-root");
        TagCategoryDomainAggregate category = newCategory("cat-root", null);
        TestIo.output("name", category.getName());
        assertEquals("cat-root", category.getId().getValue());
        assertEquals("开发", category.getName());
        assertNull(category.getParentId());
        assertEquals(1, category.getSort());
        assertEquals("开发类标签", category.getDescription());
        assertFalse(category.isBuiltIn());
    }

    @Test
    void shouldExposeParentIdWhenConstructedWithParent() {
        TestIo.input("parentId", "cat-parent");
        TagCategoryDomainAggregate category = newCategory("cat-child", "cat-parent");
        TestIo.output("parentId", category.getParentId().getValue());
        assertEquals("cat-parent", category.getParentId().getValue());
    }

    @Test
    void shouldUpdateMutableFieldsViaBehaviourMethods() {
        TestIo.input("rename", "前端");
        TagCategoryDomainAggregate category = newCategory("cat-1", null);
        category.rename("前端");
        category.reparent(new TagCategoryIdDomainValueObj("cat-parent"));
        category.resort(9);
        category.changeDescription("前端类标签");
        TestIo.output("name", category.getName());
        assertEquals("前端", category.getName());
        assertEquals("cat-parent", category.getParentId().getValue());
        assertEquals(9, category.getSort());
        assertEquals("前端类标签", category.getDescription());
    }

    @Test
    void shouldReparentToNullForRootNode() {
        TestIo.input("reparent", (Object) null);
        TagCategoryDomainAggregate category = newCategory("cat-2", "cat-parent");
        category.reparent(null);
        TestIo.output("parentId", (Object) category.getParentId());
        assertNull(category.getParentId());
    }

    @Test
    void shouldMarkBuiltInAndReflectFlag() {
        TestIo.input("markBuiltIn", true);
        TagCategoryDomainAggregate category = newCategory("cat-3", null);
        category.markBuiltIn();
        TestIo.output("builtIn", category.isBuiltIn());
        assertTrue(category.isBuiltIn());
    }

    @Test
    void shouldRestoreBuiltInFlagFromInfrastructure() {
        TestIo.input("setBuiltIn", false);
        TagCategoryDomainAggregate category = newCategory("cat-4", null);
        category.markBuiltIn();
        category.setBuiltIn(false);
        TestIo.output("builtIn", category.isBuiltIn());
        assertFalse(category.isBuiltIn());
    }

    @Test
    void shouldThrowWhenBuiltInCategoryDeletedWithoutGrant() {
        TestIo.input("builtinDeleteGranted", false);
        TagCategoryDomainAggregate category = newCategory("cat-5", null);
        category.markBuiltIn();
        TestIo.output("exceptionClass", BuiltInEntityProtectedExceptionDomainException.class.getSimpleName());
        BuiltInEntityProtectedExceptionDomainException exception = assertThrows(
                BuiltInEntityProtectedExceptionDomainException.class, () -> category.assertDeletable(false));
        assertEquals("系统内置标签类别 (cat-5) 不允许删除，主键不可变", exception.getMessage());
    }

    @Test
    void shouldAllowDeletingBuiltInCategoryWithGrant() {
        TestIo.input("builtinDeleteGranted", true);
        TagCategoryDomainAggregate category = newCategory("cat-6", null);
        category.markBuiltIn();
        TestIo.output("thrown", false);
        assertDoesNotThrow(() -> category.assertDeletable(true));
    }

    @Test
    void shouldAllowDeletingNonBuiltInCategoryWithoutGrant() {
        TestIo.input("builtinDeleteGranted", false);
        TagCategoryDomainAggregate category = newCategory("cat-7", null);
        TestIo.output("thrown", false);
        assertDoesNotThrow(() -> category.assertDeletable(false));
    }

}
