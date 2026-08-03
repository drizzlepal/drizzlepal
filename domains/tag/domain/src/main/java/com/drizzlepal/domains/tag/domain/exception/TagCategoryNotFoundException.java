package com.drizzlepal.domains.tag.domain.exception;

/** 标签类别不存在异常。 */
public class TagCategoryNotFoundException extends RuntimeException {

    public TagCategoryNotFoundException(String categoryId) {
        super("标签类别不存在: " + categoryId);
    }

}
