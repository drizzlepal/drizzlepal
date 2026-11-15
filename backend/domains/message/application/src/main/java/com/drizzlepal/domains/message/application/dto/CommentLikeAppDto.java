package com.drizzlepal.domains.message.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 评论点赞操作结果。 */
public class CommentLikeAppDto implements ApplicationDto {

    /**
     * 点赞总数
     */
    private final Integer likeCount;

    /**
     * 当前用户是否已点赞
     */
    private final Boolean liked;

    /**
     * 构造评论点赞操作结果。
     *
     * @param likeCount 点赞总数
     * @param liked     当前用户是否已点赞
     */
    public CommentLikeAppDto(Integer likeCount, Boolean liked) {
        this.likeCount = likeCount;
        this.liked = liked;
    }

    /** 获取点赞总数。 */
    public Integer getLikeCount() {
        return likeCount;
    }

    /** 获取当前用户是否已点赞。 */
    public Boolean getLiked() {
        return liked;
    }

}
