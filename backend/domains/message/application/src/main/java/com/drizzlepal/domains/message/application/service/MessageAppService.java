package com.drizzlepal.domains.message.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.message.application.dto.CommentCreateAppDto;
import com.drizzlepal.domains.message.application.dto.CommentAppDto;
import com.drizzlepal.domains.message.application.dto.CommentLikeAppDto;
import com.drizzlepal.domains.message.application.dto.CommentPageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageAppDto;
import com.drizzlepal.domains.message.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageReadAllAppDto;
import com.drizzlepal.domains.message.application.dto.ReadAllAppDto;
import com.drizzlepal.domains.message.application.dto.SendMessageAppDto;

/** 消息与评论应用服务接口。 */
public interface MessageAppService extends ApplicationService {

    /**
     * 分页查询我的消息。
     *
     * @param query
     *        分页查询命令
     * @param userId
     *        当前登录用户 ID
     * @return 消息分页结果
     */
    PageResult<MessageAppDto> listMessages(MessagePageAppDto query, String userId);

    /**
     * 查询我的未读消息总数。
     *
     * @param userId
     *        当前登录用户 ID
     * @return 未读消息总数
     */
    Integer countUnread(String userId);

    /**
     * 标单条消息已读。
     *
     * @param messageId
     *        消息 ID
     * @param userId
     *        当前登录用户 ID
     * @return 更新后的消息 DTO
     */
    MessageAppDto markRead(String messageId, String userId);

    /**
     * 标记当前用户全部未读消息为已读，或按指定 ID 列表标记已读。
     *
     * @param cmd
     *        标记全部已读命令
     * @param userId
     *        当前登录用户 ID
     * @return 标记结果
     */
    ReadAllAppDto markAllRead(MessageReadAllAppDto cmd, String userId);

    /**
     * 发送站内信。
     *
     * @param cmd      发送站内信命令
     * @param senderId 发送方用户 ID
     * @return 新创建的消息 DTO
     */
    MessageAppDto sendMessage(SendMessageAppDto cmd, String senderId);

    /**
     * 按目标查询评论列表（已嵌套子评论）。
     *
     * @param query
     *        评论分页查询命令
     * @return 评论分页结果
     */
    PageResult<CommentAppDto> listComments(CommentPageAppDto query);

    /**
     * 发表评论/回复。
     *
     * @param cmd
     *        发表评论命令
     * @param authorId
     *        当前登录用户 ID
     * @return 新创建的评论 DTO
     */
    CommentAppDto createComment(CommentCreateAppDto cmd, String authorId);

    /**
     * 删除自己发布的评论（软删除）。
     *
     * @param commentId
     *        评论 ID
     * @param userId
     *        当前登录用户 ID
     */
    void deleteComment(String commentId, String userId);

    /**
     * 评论点赞/取消点赞（切换）。
     *
     * @param commentId
     *        评论 ID
     * @param userId
     *        当前登录用户 ID
     * @return 点赞结果（点赞总数、当前用户是否已点赞）
     */
    CommentLikeAppDto toggleCommentLike(String commentId, String userId);

    /**
     * 根据评论 ID 列表批量查询评论（用于构建嵌套结构）。
     *
     * @param commentIds
     *        评论 ID 列表
     * @return 评论 DTO 列表
     */
    List<CommentAppDto> findCommentsByIds(List<String> commentIds);

}
