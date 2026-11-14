package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TagExceptionDomainExceptionTest extends DomainException {

    TagExceptionDomainExceptionTest() {
        super("test");
    }

    @Test
    void shouldDeriveErrorCodeFromTagSlugDuplicate() {
        DomainException ex = new TagSlugDuplicateExceptionDomainException("java");
        TestIo.input("slug", "java");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagSlugDuplicate", ex.getErrorCode());
        assertEquals("该 slug 已被其他标签占用: java", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagCategoryNotProvided() {
        DomainException ex = new TagCategoryNotProvidedExceptionDomainException();
        TestIo.input("args", (Object) null);
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagCategoryNotProvided", ex.getErrorCode());
        assertEquals("标签必须至少属于一个类别", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagCategoryDeleteNotAllowed() {
        DomainException ex = new TagCategoryDeleteNotAllowedExceptionDomainException("存在子类别，不允许删除");
        TestIo.input("message", "存在子类别，不允许删除");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagCategoryDeleteNotAllowed", ex.getErrorCode());
        assertEquals("存在子类别，不允许删除", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagNotFound() {
        DomainException ex = new TagNotFoundExceptionDomainException("tag-1");
        TestIo.input("tagId", "tag-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagNotFound", ex.getErrorCode());
        assertEquals("标签不存在: tag-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagReferenced() {
        DomainException ex = new TagReferencedExceptionDomainException("tag-1", 3L);
        TestIo.input("tagId", "tag-1");
        TestIo.input("references", 3L);
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagReferenced", ex.getErrorCode());
        assertEquals("标签 tag-1 仍被引用 3 处，无法删除；请先解除引用或改用合并", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagNameDuplicate() {
        DomainException ex = new TagNameDuplicateExceptionDomainException("Java");
        TestIo.input("name", "Java");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagNameDuplicate", ex.getErrorCode());
        assertEquals("已存在同名标签: Java", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagMergeInvalid() {
        DomainException ex = new TagMergeInvalidExceptionDomainException("标签不能合并到自身");
        TestIo.input("message", "标签不能合并到自身");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagMergeInvalid", ex.getErrorCode());
        assertEquals("标签不能合并到自身", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagCategoryNotFound() {
        DomainException ex = new TagCategoryNotFoundExceptionDomainException("cat-1");
        TestIo.input("categoryId", "cat-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagCategoryNotFound", ex.getErrorCode());
        assertEquals("标签类别不存在: cat-1", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagCategoryNameDuplicate() {
        DomainException ex = new TagCategoryNameDuplicateExceptionDomainException("开发");
        TestIo.input("name", "开发");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagCategoryNameDuplicate", ex.getErrorCode());
        assertEquals("标签类别名称已存在: 开发", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromInvalidTagCategoryTree() {
        DomainException ex = new InvalidTagCategoryTreeExceptionDomainException("类别树存在环");
        TestIo.input("message", "类别树存在环");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("InvalidTagCategoryTree", ex.getErrorCode());
        assertEquals("类别树存在环", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromBuiltInEntityProtected() {
        DomainException ex = new BuiltInEntityProtectedExceptionDomainException("标签", "tag-1");
        TestIo.input("entity", "标签");
        TestIo.input("id", "tag-1");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("BuiltInEntityProtected", ex.getErrorCode());
        assertEquals("系统内置标签 (tag-1) 不允许删除，主键不可变", ex.getMessage());
    }

    @Test
    void shouldDeriveErrorCodeFromTagAliasDuplicate() {
        DomainException ex = new TagAliasDuplicateExceptionDomainException("Java");
        TestIo.input("alias", "Java");
        TestIo.output("errorCode", ex.getErrorCode());
        TestIo.output("message", ex.getMessage());
        assertEquals("TagAliasDuplicate", ex.getErrorCode());
        assertEquals("该别名已被其他标签占用: Java", ex.getMessage());
    }

    @Test
    void shouldBeRuntimeExceptionOfDomainLayer() {
        DomainException ex = new TagNotFoundExceptionDomainException("tag-1");
        TestIo.input("tagId", "tag-1");
        TestIo.output("isRuntimeException", ex instanceof RuntimeException);
        assertInstanceOf(RuntimeException.class, ex);
        assertInstanceOf(DomainException.class, ex);
    }

}
