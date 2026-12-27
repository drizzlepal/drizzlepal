package com.drizzlepal.domains.message.application.assembler;

import java.util.List;

import com.drizzlepal.domains.message.application.dto.CommentAppDto;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.common.application.assembler.ApplicationAssembler;

/** 评论领域模型与 DTO 之间的装配器。 */
public final class CommentAppAssembler implements ApplicationAssembler {

    private CommentAppAssembler() {}

    /**
     * 将评论领域模型转换为 DTO。
     *
     * @param comment
     *        评论领域模型
     * @param children
     *        子评论 DTO 列表
     * @param authorName
     *        评论作者展示名，为空时回退为作者 ID
     * @return 评论 DTO
     */
    public static CommentAppDto toDto(CommentDomainAggregate comment, List<CommentAppDto> children,
            String authorName) {
        String displayName = authorName == null || authorName.isBlank() ? comment.getAuthorId() : authorName;
        return new CommentAppDto(comment.getId(), comment.getTargetType(), comment.getTargetId(), comment.getAuthorId(),
                displayName, comment.getParentId(), comment.getContent(), comment.getLikeCount(),
                comment.getStatus(), comment.getCreatedAt(), children);
    }

}
