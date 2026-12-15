package com.drizzlepal.domains.message.infrastructure.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.logging.sink.RecordPolicy;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.message.application.dto.CommentAppDto;
import com.drizzlepal.domains.message.application.dto.CommentLikeAppDto;
import com.drizzlepal.domains.message.application.dto.CommentPageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageAppDto;
import com.drizzlepal.domains.message.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageReadAllAppDto;
import com.drizzlepal.domains.message.application.dto.ReadAllAppDto;
import com.drizzlepal.domains.message.application.service.MessageAppService;
import com.drizzlepal.domains.message.infrastructure.controller.request.CommentCreateInfraRequest;
import com.drizzlepal.domains.message.infrastructure.controller.request.SendMessageInfraRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** 消息与评论 HTTP 控制器，前缀 {@code /api/message}。 */
@Tag(name = "消息与评论")
@RestController
@RequestMapping("/api/message")
public class MessageInfraController implements InfrastructureController {

    /** 消息与评论应用服务。 */
    private final MessageAppService messageService;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造消息与评论 HTTP 控制器。
     *
     * @param messageService       消息与评论应用服务
     * @param tokenContextProvider 令牌上下文提供者
     */
    public MessageInfraController(MessageAppService messageService, TokenContextProvider tokenContextProvider) {
        this.messageService = messageService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页查询我的消息。
     *
     * @param page       页码
     * @param size       每页大小
     * @param readStatus 按已读状态过滤，可选
     * @param relatedId  按关联业务 ID 过滤，可选
     * @return 消息分页结果
     */
    @Operation(summary = "分页查询我的消息")
    @TraceLog(recordPolicy = RecordPolicy.RATE_LIMIT, rateLimitIntervalMs = 60_000)
    @RequirePermission("api.message.list")
    @GetMapping("/messages")
    public ResponseEntity<PageResult<MessageAppDto>> listMessages(@RequestParam int page, @RequestParam int size,
            @RequestParam(required = false) Boolean readStatus, @RequestParam(required = false) String relatedId) {
        if (page < 1) {
            throw new AccessDeniedException("页码必须大于等于 1");
        }
        if (size < 1 || size > 100) {
            throw new AccessDeniedException("每页大小必须在 1~100 之间");
        }
        String userId = currentUserId();
        PageResult<MessageAppDto> result = messageService
                .listMessages(new MessagePageAppDto(page, size, readStatus, relatedId), userId);
        return ResponseEntity.ok(result);
    }

    /**
     * 查询我的未读消息总数。
     *
     * @return 未读消息总数
     */
    @Operation(summary = "查询我的未读消息总数")
    @TraceLog(recordPolicy = RecordPolicy.RATE_LIMIT, rateLimitIntervalMs = 60_000)
    @RequirePermission("api.message.list")
    @GetMapping("/messages/unread-count")
    public ResponseEntity<Integer> countUnread() {
        String userId = currentUserId();
        Integer count = messageService.countUnread(userId);
        return ResponseEntity.ok(count);
    }

    /**
     * 标单条消息已读。
     *
     * @param messageId 消息 ID
     * @return 更新后的消息 DTO
     */
    @Operation(summary = "标单条消息已读")
    @TraceLog
    @RequirePermission("api.message.read")
    @PostMapping("/messages/{messageId}/read")
    public ResponseEntity<MessageAppDto> markRead(@PathVariable String messageId) {
        if (messageId == null || messageId.isBlank()) {
            throw new AccessDeniedException("消息 ID 不能为空");
        }
        String userId = currentUserId();
        MessageAppDto dto = messageService.markRead(messageId, userId);
        return ResponseEntity.ok(dto);
    }

    /**
     * 标记当前用户全部未读消息为已读，或按指定 ID 列表标记已读。
     *
     * @param messageIds 可选消息 ID 列表，不传或空数组表示标记全部
     * @return 标记结果
     */
    @Operation(summary = "标记全部已读")
    @TraceLog
    @RequirePermission("api.message.read")
    @PostMapping("/messages/read-all")
    public ResponseEntity<ReadAllAppDto> markAllRead(@RequestBody(required = false) List<String> messageIds) {
        String userId = currentUserId();

        ReadAllAppDto result = messageService.markAllRead(new MessageReadAllAppDto(messageIds), userId);
        return ResponseEntity.ok(result);
    }

    /**
     * 发送站内信。
     *
     * @param request 发送站内信请求
     * @return 新创建的消息 DTO
     */
    @Operation(summary = "发送站内信")
    @TraceLog
    @RequirePermission("api.message.send")
    @PostMapping("/messages")
    public ResponseEntity<MessageAppDto> sendMessage(@RequestBody SendMessageInfraRequest request) {
        if (request == null) {
            throw new AccessDeniedException("请求体不能为空");
        }
        request.validate();
        String senderId = currentUserId();
        MessageAppDto dto = messageService.sendMessage(request.toCommand(), senderId);
        return ResponseEntity.status(201).body(dto);
    }

    /**
     * 按目标查询评论列表（已嵌套子评论）。
     *
     * @param targetType 目标资源类型
     * @param targetId   目标资源主键 ID
     * @param page       页码
     * @param size       每页大小
     * @return 评论分页结果
     */
    @Operation(summary = "按目标查询评论列表")
    @TraceLog
    @RequirePermission("api.comment.list")
    @GetMapping("/comments")
    public ResponseEntity<PageResult<CommentAppDto>> listComments(@RequestParam String targetType,
            @RequestParam String targetId, @RequestParam int page, @RequestParam int size) {
        if (targetType == null || targetType.isBlank()) {
            throw new AccessDeniedException("目标资源类型不能为空");
        }
        if (targetId == null || targetId.isBlank()) {
            throw new AccessDeniedException("目标资源 ID 不能为空");
        }
        if (page < 1) {
            throw new AccessDeniedException("页码必须大于等于 1");
        }
        if (size < 1 || size > 100) {
            throw new AccessDeniedException("每页大小必须在 1~100 之间");
        }
        PageResult<CommentAppDto> result = messageService
                .listComments(new CommentPageAppDto(targetType, targetId, page, size));
        return ResponseEntity.ok(result);
    }

    /**
     * 发表评论/回复。
     *
     * @param request 发表评论请求
     * @return 新创建的评论 DTO
     */
    @Operation(summary = "发表评论/回复")
    @TraceLog
    @RequirePermission("api.comment.create")
    @PostMapping("/comments")
    public ResponseEntity<CommentAppDto> createComment(@RequestBody CommentCreateInfraRequest request) {
        if (request == null) {
            throw new AccessDeniedException("请求体不能为空");
        }
        request.validate();
        String userId = currentUserId();
        CommentAppDto dto = messageService.createComment(request.toCommand(), userId);
        return ResponseEntity.status(201).body(dto);
    }

    /**
     * 删除自己发布的评论（软删除）。
     *
     * @param commentId 评论 ID
     * @return 无内容响应
     */
    @Operation(summary = "删除自己发布的评论")
    @TraceLog
    @RequirePermission("api.comment.delete")
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable String commentId) {
        if (commentId == null || commentId.isBlank()) {
            throw new AccessDeniedException("评论 ID 不能为空");
        }
        String userId = currentUserId();
        messageService.deleteComment(commentId, userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * 评论点赞/取消点赞（切换）。
     *
     * @param commentId 评论 ID
     * @return 点赞结果（点赞总数、当前用户是否已点赞）
     */
    @Operation(summary = "评论点赞/取消点赞")
    @TraceLog
    @RequirePermission("api.comment.like")
    @PostMapping("/comments/{commentId}/like")
    public ResponseEntity<CommentLikeAppDto> toggleCommentLike(@PathVariable String commentId) {
        if (commentId == null || commentId.isBlank()) {
            throw new AccessDeniedException("评论 ID 不能为空");
        }
        String userId = currentUserId();
        CommentLikeAppDto result = messageService.toggleCommentLike(commentId, userId);
        return ResponseEntity.ok(result);
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}
