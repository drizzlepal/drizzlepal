package com.drizzlepal.domains.tag.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 标签 slug 重复异常。 */
public class TagSlugDuplicateException extends DomainException {

    public TagSlugDuplicateException(String slug) {
        super("该 slug 已被其他标签占用: " + slug);
    }

}
