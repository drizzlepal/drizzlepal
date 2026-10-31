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
     * @return 评论 DTO
     */
    public static CommentAppDto toDto(CommentDomainAggregate comment, List<CommentAppDto> children) {
        return new CommentAppDto(comment.getId(), comment.getTargetType(), comment.getTargetId(), comment.getAuthorId(),
                resolveAuthorName(comment.getAuthorId()), comment.getParentId(), comment.getContent(),
                comment.getLikeCount(), comment.getStatus(), comment.getCreatedAt(), children);
    }

    /**
     * 根据作者 ID 解析作者展示名。当前简化实现直接返回作者 ID，后续可接入用户域查询真实昵称。
     *
     * @param authorId
     *        作者用户 ID
     * @return 作者展示名
     */
    private static String resolveAuthorName(String authorId) {
        return authorId;
    }

}
