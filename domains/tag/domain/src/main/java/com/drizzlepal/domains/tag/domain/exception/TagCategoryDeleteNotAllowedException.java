package com.drizzlepal.domains.tag.domain.exception;

/** 标签类别不允许删除异常。 */
public class TagCategoryDeleteNotAllowedException extends RuntimeException {

    public TagCategoryDeleteNotAllowedException(String message) {
        super(message);
    }

}
