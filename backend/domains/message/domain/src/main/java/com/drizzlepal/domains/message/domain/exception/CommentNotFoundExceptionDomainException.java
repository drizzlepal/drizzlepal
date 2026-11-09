package com.drizzlepal.domains.message.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 评论不存在异常，映射为 HTTP 404。 */
public class CommentNotFoundExceptionDomainException extends DomainException {

    /**
     * 构造评论不存在异常。
     *
     * @param commentId 评论 ID
     */
    public CommentNotFoundExceptionDomainException(String commentId) {
        super("评论不存在: " + commentId);
    }

}
