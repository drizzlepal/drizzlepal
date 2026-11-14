package com.drizzlepal.domains.tag.domain.model.aggregate;

import java.util.LinkedHashSet;
import java.util.Set;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.tag.domain.exception.BuiltInEntityProtectedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagCategoryNotProvidedExceptionDomainException;
import com.drizzlepal.domains.tag.domain.exception.TagMergeInvalidExceptionDomainException;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TagDomainAggregateTest implements DomainAggregate {

    private TagDomainAggregate newTag(String idValue, Set<TagCategoryIdDomainValueObj> categoryIds) {
        return new TagDomainAggregate(new TagIdDomainValueObj(idValue), "Java", "java", "#FF0000", "标签描述",
                categoryIds);
    }

    @Test
    void shouldConstructWithCategoryIdsAndExposeGetters() {
        Set<TagCategoryIdDomainValueObj> categoryIds = new LinkedHashSet<>();
        categoryIds.add(new TagCategoryIdDomainValueObj("cat-1"));
        categoryIds.add(new TagCategoryIdDomainValueObj("cat-2"));
        TestIo.input("id", "tag-1");
        TagDomainAggregate tag = newTag("tag-1", categoryIds);
        TestIo.output("name", tag.getName());
        assertEquals("tag-1", tag.getId().getValue());
        assertEquals("Java", tag.getName());
        assertEquals("java", tag.getSlug());
        assertEquals("#FF0000", tag.getColor());
        assertEquals("标签描述", tag.getDescription());
        assertFalse(tag.isBuiltIn());
        assertEquals(0, tag.getUsageCount());
        assertEquals(Set.of(new TagCategoryIdDomainValueObj("cat-1"), new TagCategoryIdDomainValueObj("cat-2")),
                tag.getCategoryIds());
        assertTrue(tag.belongsToCategory(new TagCategoryIdDomainValueObj("cat-1")));
        assertFalse(tag.belongsToCategory(new TagCategoryIdDomainValueObj("cat-9")));
    }

    @Test
    void shouldConstructWithNullCategoryIds() {
        TestIo.input("categoryIds", (Object) null);
        TagDomainAggregate tag = newTag("tag-2", null);
        TestIo.output("categoryIdsSize", tag.getCategoryIds().size());
        assertTrue(tag.getCategoryIds().isEmpty());
    }

    @Test
    void shouldIgnoreNullCategoryWhenAdding() {
        TestIo.input("addCategory", (Object) null);
        TagDomainAggregate tag = newTag("tag-3", null);
        tag.addCategory(null);
        TestIo.output("categoryIdsSize", tag.getCategoryIds().size());
        assertTrue(tag.getCategoryIds().isEmpty());
    }

    @Test
    void shouldUpdateMutableFieldsViaBehaviourMethods() {
        TestIo.input("rename", "JavaSE");
        TagDomainAggregate tag = newTag("tag-4", null);
        tag.rename("JavaSE");
        tag.changeSlug("java-se");
        tag.recolor("#00FF00");
        tag.changeDescription("新描述");
        TestIo.output("name", tag.getName());
        assertEquals("JavaSE", tag.getName());
        assertEquals("java-se", tag.getSlug());
        assertEquals("#00FF00", tag.getColor());
        assertEquals("新描述", tag.getDescription());
    }

    @Test
    void shouldMarkBuiltInAndReflectFlag() {
        TestIo.input("markBuiltIn", true);
        TagDomainAggregate tag = newTag("tag-5", null);
        tag.markBuiltIn();
        TestIo.output("builtIn", tag.isBuiltIn());
        assertTrue(tag.isBuiltIn());
    }

    @Test
    void shouldRestoreBuiltInFlagFromInfrastructure() {
        TestIo.input("setBuiltIn", false);
        TagDomainAggregate tag = newTag("tag-6", null);
        tag.setBuiltIn(false);
        TestIo.output("builtIn", tag.isBuiltIn());
        assertFalse(tag.isBuiltIn());
    }

    @Test
    void shouldAddAndRemoveCategoryIdempotently() {
        TestIo.input("addCategory", "cat-1");
        TagDomainAggregate tag = newTag("tag-7", null);
        tag.addCategory(new TagCategoryIdDomainValueObj("cat-1"));
        tag.addCategory(new TagCategoryIdDomainValueObj("cat-1"));
        assertEquals(1, tag.getCategoryIds().size());
        tag.removeCategory(new TagCategoryIdDomainValueObj("cat-1"));
        tag.removeCategory(new TagCategoryIdDomainValueObj("cat-1"));
        TestIo.output("categoryIdsSize", tag.getCategoryIds().size());
        assertTrue(tag.getCategoryIds().isEmpty());
    }

    @Test
    void shouldReplaceCategoriesWithNonNullSet() {
        TestIo.input("replaceCategories", "cat-2,cat-3");
        TagDomainAggregate tag = newTag("tag-8", Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        tag.replaceCategories(Set.of(new TagCategoryIdDomainValueObj("cat-2"), new TagCategoryIdDomainValueObj("cat-3")));
        TestIo.output("categoryIdsSize", tag.getCategoryIds().size());
        assertEquals(2, tag.getCategoryIds().size());
        assertTrue(tag.belongsToCategory(new TagCategoryIdDomainValueObj("cat-2")));
        assertTrue(tag.belongsToCategory(new TagCategoryIdDomainValueObj("cat-3")));
        assertFalse(tag.belongsToCategory(new TagCategoryIdDomainValueObj("cat-1")));
    }

    @Test
    void shouldThrowWhenReplacingCategoriesWithEmptySet() {
        TestIo.input("replaceCategories", (Object) null);
        TagDomainAggregate tag = newTag("tag-9", Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        TestIo.output("exceptionClass", TagCategoryNotProvidedExceptionDomainException.class.getSimpleName());
        assertThrows(TagCategoryNotProvidedExceptionDomainException.class, () -> tag.replaceCategories(null));
        assertThrows(TagCategoryNotProvidedExceptionDomainException.class, () -> tag.replaceCategories(Set.of()));
        assertEquals(1, tag.getCategoryIds().size());
    }

    @Test
    void shouldThrowWhenBuiltInTagDeletedWithoutGrant() {
        TestIo.input("builtinDeleteGranted", false);
        TagDomainAggregate tag = newTag("tag-10", null);
        tag.markBuiltIn();
        TestIo.output("exceptionClass", BuiltInEntityProtectedExceptionDomainException.class.getSimpleName());
        BuiltInEntityProtectedExceptionDomainException exception = assertThrows(
                BuiltInEntityProtectedExceptionDomainException.class, () -> tag.assertDeletable(false));
        assertEquals("系统内置标签 (tag-10) 不允许删除，主键不可变", exception.getMessage());
    }

    @Test
    void shouldAllowDeletingBuiltInTagWithGrant() {
        TestIo.input("builtinDeleteGranted", true);
        TagDomainAggregate tag = newTag("tag-11", null);
        tag.markBuiltIn();
        tag.assertDeletable(true);
        TestIo.output("thrown", false);
        assertDoesNotThrow(() -> tag.assertDeletable(true));
    }

    @Test
    void shouldAllowDeletingNonBuiltInTagWithoutGrant() {
        TestIo.input("builtinDeleteGranted", false);
        TagDomainAggregate tag = newTag("tag-12", null);
        tag.assertDeletable(false);
        TestIo.output("thrown", false);
        assertDoesNotThrow(() -> tag.assertDeletable(false));
    }

    @Test
    void shouldManageAliasesWithTrimAndBlankFiltering() {
        TestIo.input("aliases", "  Java  , J2SE , blank ");
        TagDomainAggregate tag = newTag("tag-13", null);
        tag.addAlias("  Java  ");
        tag.addAlias("J2SE");
        tag.addAlias("Java");
        tag.addAlias("   ");
        tag.addAlias((String) null);
        assertEquals(Set.of("Java", "J2SE"), tag.getAliases());
        tag.removeAlias("J2SE");
        tag.removeAlias("不存在");
        TestIo.output("aliases", tag.getAliases().toString());
        assertEquals(Set.of("Java"), tag.getAliases());
    }

    @Test
    void shouldReplaceAliasesIncludingClearingWithNull() {
        TestIo.input("replaceAliases", "a1,a2");
        TagDomainAggregate tag = newTag("tag-14", null);
        tag.addAlias("old");
        tag.replaceAliases(Set.of("a1", "a2", " "));
        assertEquals(Set.of("a1", "a2"), tag.getAliases());
        tag.replaceAliases(null);
        TestIo.output("aliasesSize", tag.getAliases().size());
        assertTrue(tag.getAliases().isEmpty());
    }

    @Test
    void shouldExposeUnmodifiableCategoryAndAliasViews() {
        TestIo.input("operation", "add-to-unmodifiable-view");
        TagDomainAggregate tag = newTag("tag-15", null);
        tag.addAlias("Java");
        tag.addCategory(new TagCategoryIdDomainValueObj("cat-1"));
        TestIo.output("unmodifiable", true);
        assertThrows(UnsupportedOperationException.class, () -> tag.getCategoryIds().add(new TagCategoryIdDomainValueObj("cat-2")));
        assertThrows(UnsupportedOperationException.class, () -> tag.getAliases().add("hack"));
    }

    @Test
    void shouldSetAndExposeUsageCount() {
        TestIo.input("usageCount", 7);
        TagDomainAggregate tag = newTag("tag-16", null);
        tag.setUsageCount(7);
        TestIo.output("usageCount", tag.getUsageCount());
        assertEquals(7, tag.getUsageCount());
    }

    @Test
    void shouldThrowWhenMergingIntoNullTarget() {
        TestIo.input("target", (Object) null);
        TagDomainAggregate tag = newTag("tag-17", null);
        TestIo.output("exceptionClass", TagMergeInvalidExceptionDomainException.class.getSimpleName());
        TagMergeInvalidExceptionDomainException exception = assertThrows(TagMergeInvalidExceptionDomainException.class,
                () -> tag.assertMergeableInto(null));
        assertEquals("合并目标标签不存在", exception.getMessage());
    }

    @Test
    void shouldThrowWhenMergingIntoSelf() {
        TestIo.input("target", "tag-18");
        TagDomainAggregate tag = newTag("tag-18", null);
        TestIo.output("exceptionClass", TagMergeInvalidExceptionDomainException.class.getSimpleName());
        TagMergeInvalidExceptionDomainException exception = assertThrows(TagMergeInvalidExceptionDomainException.class,
                () -> tag.assertMergeableInto(tag));
        assertEquals("标签不能合并到自身", exception.getMessage());
    }

    @Test
    void shouldThrowWhenMergeTargetIsDeleted() {
        TestIo.input("targetDeleted", true);
        TagDomainAggregate source = newTag("tag-19", null);
        TagDomainAggregate target = newTag("tag-20", null);
        target.markDeleted("admin");
        TestIo.output("exceptionClass", TagMergeInvalidExceptionDomainException.class.getSimpleName());
        TagMergeInvalidExceptionDomainException exception = assertThrows(TagMergeInvalidExceptionDomainException.class,
                () -> source.assertMergeableInto(target));
        assertEquals("合并目标标签已被删除", exception.getMessage());
    }

    @Test
    void shouldPassMergeAssertionForActiveDifferentTarget() {
        TestIo.input("target", "tag-21");
        TagDomainAggregate source = newTag("tag-19", null);
        TagDomainAggregate target = newTag("tag-21", null);
        TestIo.output("thrown", false);
        assertDoesNotThrow(() -> source.assertMergeableInto(target));
    }

    @Test
    void shouldIgnoreNullSourceWhenAbsorbing() {
        TestIo.input("source", (Object) null);
        TagDomainAggregate tag = newTag("tag-22", null);
        tag.absorb(null);
        TestIo.output("usageCount", tag.getUsageCount());
        assertEquals(0, tag.getUsageCount());
        assertTrue(tag.getCategoryIds().isEmpty());
        assertTrue(tag.getAliases().isEmpty());
    }

    @Test
    void shouldAbsorbCategoriesAliasesAndUsageCountFromSource() {
        TestIo.input("source", "tag-src");
        TagDomainAggregate target = newTag("tag-23", Set.of(new TagCategoryIdDomainValueObj("cat-1")));
        TagDomainAggregate source = new TagDomainAggregate(new TagIdDomainValueObj("tag-src"), "JavaEE", null, null, null,
                Set.of(new TagCategoryIdDomainValueObj("cat-1"), new TagCategoryIdDomainValueObj("cat-2")));
        source.addAlias("Java");
        source.addAlias("JavaEE");
        source.addAlias("  ");
        source.setUsageCount(5);
        target.setUsageCount(3);
        target.absorb(source);
        TestIo.output("usageCount", target.getUsageCount());
        assertEquals(8, target.getUsageCount());
        assertEquals(2, target.getCategoryIds().size());
        assertTrue(target.belongsToCategory(new TagCategoryIdDomainValueObj("cat-2")));
        assertEquals(Set.of("Java", "JavaEE"), target.getAliases());
    }

}
