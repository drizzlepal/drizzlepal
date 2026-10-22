package com.drizzlepal.domains.message.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.message.application.command.CommentCreateCmd;
import com.drizzlepal.domains.message.application.command.CommentPageQuery;
import com.drizzlepal.domains.message.application.command.MessagePageQuery;
import com.drizzlepal.domains.message.application.command.MessageReadAllCmd;
import com.drizzlepal.domains.message.application.result.CommentDTO;
import com.drizzlepal.domains.message.application.result.MessageDTO;
import com.drizzlepal.domains.message.application.result.ReadAllResult;

/** 消息与评论应用服务接口。 */
public interface MessageService extends ApplicationService {

    /**
     * 分页查询我的消息。
     *
     * @param query
     *        分页查询命令
     * @param userId
     *        当前登录用户 ID
     * @return 消息分页结果
     */
    PageResult<MessageDTO> listMessages(MessagePageQuery query, String userId);

    /**
     * 标单条消息已读。
     *
     * @param messageId
     *        消息 ID
     * @param userId
     *        当前登录用户 ID
     * @return 更新后的消息 DTO
     */
    MessageDTO markRead(String messageId, String userId);

    /**
     * 标记当前用户全部未读消息为已读，或按指定 ID 列表标记已读。
     *
     * @param cmd
     *        标记全部已读命令
     * @param userId
     *        当前登录用户 ID
     * @return 标记结果
     */
    ReadAllResult markAllRead(MessageReadAllCmd cmd, String userId);

    /**
     * 按目标查询评论列表（已嵌套子评论）。
     *
     * @param query
     *        评论分页查询命令
     * @return 评论分页结果
     */
    PageResult<CommentDTO> listComments(CommentPageQuery query);

    /**
     * 发表评论/回复。
     *
     * @param cmd
     *        发表评论命令
     * @param authorId
     *        当前登录用户 ID
     * @return 新创建的评论 DTO
     */
    CommentDTO createComment(CommentCreateCmd cmd, String authorId);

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
     * 根据评论 ID 列表批量查询评论（用于构建嵌套结构）。
     *
     * @param commentIds
     *        评论 ID 列表
     * @return 评论 DTO 列表
     */
    List<CommentDTO> findCommentsByIds(List<String> commentIds);

}
