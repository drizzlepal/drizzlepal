package com.drizzlepal.domains.tag.domain.exception;

/** 标签不存在异常。 */
public class TagNotFoundException extends RuntimeException {

    public TagNotFoundException(String tagId) {
        super("标签不存在: " + tagId);
    }

}
