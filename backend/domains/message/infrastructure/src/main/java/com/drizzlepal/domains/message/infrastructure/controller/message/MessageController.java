package com.drizzlepal.domains.message.infrastructure.controller.message;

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

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.message.application.command.CommentPageQuery;
import com.drizzlepal.domains.message.infrastructure.controller.message.dto.CommentCreateRequest;
import com.drizzlepal.domains.message.application.command.MessagePageQuery;
import com.drizzlepal.domains.message.application.command.MessageReadAllCmd;
import com.drizzlepal.domains.message.application.result.CommentDTO;
import com.drizzlepal.domains.message.application.result.MessageDTO;
import com.drizzlepal.domains.message.application.result.ReadAllResult;
import com.drizzlepal.domains.message.application.service.MessageService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** 消息与评论 HTTP 控制器，前缀 {@code /api/message}。 */
@Tag(name = "消息与评论")
@RestController
@RequestMapping("/api/message")
public class MessageController extends AbstractInfrastructureController {

    private final MessageService messageService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造消息与评论 HTTP 控制器。
     *
     * @param messageService
     *        消息与评论应用服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public MessageController(MessageService messageService, TokenContextProvider tokenContextProvider) {
        this.messageService = messageService;
        this.tokenContextProvider = tokenContextProvider;
    }

    /**
     * 分页查询我的消息。
     *
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @param readStatus
     *        按已读状态过滤，可选
     * @param relatedId
     *        按关联业务 ID 过滤，可选
     * @return 消息分页结果
     */
    @Operation(summary = "分页查询我的消息")
    @GetMapping("/messages")
    public ResponseEntity<PageResult<MessageDTO>> listMessages(
            @RequestParam int page,
            @RequestParam int size,
            @RequestParam(required = false) Boolean readStatus,
            @RequestParam(required = false) String relatedId) {
        if (page < 1) {
            throw new AccessDeniedException("页码必须大于等于 1");
        }
        if (size < 1 || size > 100) {
            throw new AccessDeniedException("每页大小必须在 1~100 之间");
        }
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 GET /api/message/messages page={} size={} readStatus={} relatedId={} userId={}",
                page, size, readStatus, relatedId, userId);
        PageResult<MessageDTO> result = messageService.listMessages(new MessagePageQuery(page, size, readStatus,
                relatedId), userId);
        return ResponseEntity.ok(result);
    }

    /**
     * 标单条消息已读。
     *
     * @param messageId
     *        消息 ID
     * @return 更新后的消息 DTO
     */
    @Operation(summary = "标单条消息已读")
    @PostMapping("/messages/{messageId}/read")
    public ResponseEntity<MessageDTO> markRead(@PathVariable String messageId) {
        if (messageId == null || messageId.isBlank()) {
            throw new AccessDeniedException("消息 ID 不能为空");
        }
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 POST /api/message/messages/{messageId}/read messageId={} userId={}", messageId,
                userId);
        MessageDTO dto = messageService.markRead(messageId, userId);
        return ResponseEntity.ok(dto);
    }

    /**
     * 标记当前用户全部未读消息为已读，或按指定 ID 列表标记已读。
     *
     * @param messageIds
     *        可选消息 ID 列表，不传或空数组表示标记全部
     * @return 标记结果
     */
    @Operation(summary = "标记全部已读")
    @PostMapping("/messages/read-all")
    public ResponseEntity<ReadAllResult> markAllRead(@RequestBody(required = false) List<String> messageIds) {
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 POST /api/message/messages/read-all messageIds={} userId={}", messageIds,
                userId);
        ReadAllResult result = messageService.markAllRead(new MessageReadAllCmd(messageIds), userId);
        return ResponseEntity.ok(result);
    }

    /**
     * 按目标查询评论列表（已嵌套子评论）。
     *
     * @param targetType
     *        目标资源类型
     * @param targetId
     *        目标资源主键 ID
     * @param page
     *        页码
     * @param size
     *        每页大小
     * @return 评论分页结果
     */
    @Operation(summary = "按目标查询评论列表")
    @GetMapping("/comments")
    public ResponseEntity<PageResult<CommentDTO>> listComments(
            @RequestParam String targetType,
            @RequestParam String targetId,
            @RequestParam int page,
            @RequestParam int size) {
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
        LogUtils.interfaceLog("接口调用 GET /api/message/comments targetType={} targetId={} page={} size={}", targetType,
                targetId, page, size);
        PageResult<CommentDTO> result = messageService.listComments(
                new CommentPageQuery(targetType, targetId, page, size));
        return ResponseEntity.ok(result);
    }

    /**
     * 发表评论/回复。
     *
     * @param request
     *        发表评论请求
     * @return 新创建的评论 DTO
     */
    @Operation(summary = "发表评论/回复")
    @PostMapping("/comments")
    public ResponseEntity<CommentDTO> createComment(@RequestBody CommentCreateRequest request) {
        if (request == null) {
            throw new AccessDeniedException("请求体不能为空");
        }
        request.validate();
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 POST /api/message/comments targetType={} targetId={} parentId={} userId={}",
                request.getTargetType(), request.getTargetId(), request.getParentId(), userId);
        CommentDTO dto = messageService.createComment(request.toCommand(), userId);
        return ResponseEntity.status(201).body(dto);
    }

    /**
     * 删除自己发布的评论（软删除）。
     *
     * @param commentId
     *        评论 ID
     * @return 无内容响应
     */
    @Operation(summary = "删除自己发布的评论")
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(@PathVariable String commentId) {
        if (commentId == null || commentId.isBlank()) {
            throw new AccessDeniedException("评论 ID 不能为空");
        }
        String userId = currentUserId();
        LogUtils.interfaceLog("接口调用 DELETE /api/message/comments/{commentId} commentId={} userId={}", commentId,
                userId);
        messageService.deleteComment(commentId, userId);
        return ResponseEntity.noContent().build();
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId()
                .orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}
