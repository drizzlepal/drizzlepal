package com.drizzlepal.domains.message.application.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.message.application.command.CommentCreateCmd;
import com.drizzlepal.domains.message.application.command.CommentPageQuery;
import com.drizzlepal.domains.message.application.command.MessagePageQuery;
import com.drizzlepal.domains.message.application.command.MessageReadAllCmd;
import com.drizzlepal.domains.message.application.service.MessageService;
import com.drizzlepal.domains.message.application.result.CommentDTO;
import com.drizzlepal.domains.message.application.result.MessageDTO;
import com.drizzlepal.domains.message.application.result.ReadAllResult;
import com.drizzlepal.domains.message.domain.Comment;
import com.drizzlepal.domains.message.domain.Message;
import com.drizzlepal.domains.message.domain.exception.CommentNotFoundException;
import com.drizzlepal.domains.message.domain.exception.InvalidNestedReplyException;
import com.drizzlepal.domains.message.domain.exception.MessageNotFoundException;
import com.drizzlepal.domains.message.domain.port.CommentRepository;
import com.drizzlepal.domains.message.domain.port.MessageRepository;
import com.drizzlepal.domains.message.application.assembler.CommentAssembler;
import com.drizzlepal.domains.message.application.assembler.MessageAssembler;

/** 消息与评论应用服务实现。 */
public class MessageServiceImpl extends AbstractApplicationService implements MessageService {

    private final MessageRepository messageRepository;

    private final CommentRepository commentRepository;

    /**
     * 构造消息与评论应用服务实现。
     *
     * @param messageRepository
     *        站内消息仓储
     * @param commentRepository
     *        评论仓储
     */
    public MessageServiceImpl(MessageRepository messageRepository, CommentRepository commentRepository) {
        this.messageRepository = messageRepository;
        this.commentRepository = commentRepository;
    }

    @Override
    public PageResult<MessageDTO> listMessages(MessagePageQuery query, String userId) {
        int offset = (query.getPage() - 1) * query.getSize();
        List<Message> messages = messageRepository.findByReceiverId(userId, query.getReadStatus(),
                query.getRelatedId(), offset, query.getSize());
        long total = messageRepository.countByReceiverId(userId, query.getReadStatus(), query.getRelatedId());
        List<MessageDTO> dtos = messages.stream().map(MessageAssembler::toDto).toList();
        return new PageResult<>(dtos, total, query.getPage(), query.getSize());
    }

    @Override
    public MessageDTO markRead(String messageId, String userId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new MessageNotFoundException(messageId));
        if (!userId.equals(message.getReceiverId())) {
            throw new AccessDeniedException("无权标记该消息为已读");
        }
        message.markRead();
        int updated = messageRepository.markReadById(messageId, userId);
        if (updated == 0) {
            throw new MessageNotFoundException(messageId);
        }
        return MessageAssembler.toDto(message);
    }

    @Override
    public ReadAllResult markAllRead(MessageReadAllCmd cmd, String userId) {
        int processedCount;
        if (cmd.getMessageIds() != null && !cmd.getMessageIds().isEmpty()) {
            for (String messageId : cmd.getMessageIds()) {
                Message message = messageRepository.findById(messageId)
                        .orElseThrow(() -> new MessageNotFoundException(messageId));
                if (!userId.equals(message.getReceiverId())) {
                    throw new AccessDeniedException("无权标记消息 " + messageId + " 为已读");
                }
            }
            processedCount = cmd.getMessageIds().stream()
                    .mapToInt(messageId -> messageRepository.markReadById(messageId, userId))
                    .sum();
        } else {
            processedCount = messageRepository.markAllReadByReceiverId(userId);
        }
        return new ReadAllResult(true, processedCount);
    }

    @Override
    public PageResult<CommentDTO> listComments(CommentPageQuery query) {
        int offset = (query.getPage() - 1) * query.getSize();
        // 只分页查询顶层评论，total 为顶层评论总数（不包含子回复）
        List<Comment> topLevelComments = commentRepository.findTopLevelByTarget(query.getTargetType(),
                query.getTargetId(), offset, query.getSize());
        long total = commentRepository.countTopLevelByTarget(query.getTargetType(), query.getTargetId());
        // 批量查询各顶层评论的子回复并组装树
        Map<String, List<CommentDTO>> childrenMap = new LinkedHashMap<>();
        for (Comment topLevel : topLevelComments) {
            List<Comment> children = commentRepository.findChildrenByParentId(topLevel.getId());
            List<CommentDTO> childDtos = children.stream()
                    .map(child -> CommentAssembler.toDto(child, List.of()))
                    .toList();
            childrenMap.put(topLevel.getId(), childDtos);
        }
        List<CommentDTO> dtos = topLevelComments.stream().map(comment -> {
            CommentDTO dto = CommentAssembler.toDto(comment, List.of());
            List<CommentDTO> children = childrenMap.get(dto.getId());
            if (children == null || children.isEmpty()) {
                return dto;
            }
            return new CommentDTO(dto.getId(), dto.getTargetType(), dto.getTargetId(), dto.getAuthorId(),
                    dto.getAuthorName(), dto.getParentId(), dto.getContent(), dto.getLikeCount(), dto.getStatus(),
                    dto.getCreatedAt(), children);
        }).collect(Collectors.toList());
        return new PageResult<>(dtos, total, query.getPage(), query.getSize());
    }

    @Override
    public CommentDTO createComment(CommentCreateCmd cmd, String authorId) {
        String parentId = cmd.getParentId();
        if (parentId != null && !parentId.isBlank()) {
            Comment parent = commentRepository.findById(parentId)
                    .orElseThrow(() -> new CommentNotFoundException(parentId));
            if (!parent.isTopLevel()) {
                throw new InvalidNestedReplyException("回复目标已是一级回复，不允许继续嵌套");
            }
        }

        Comment comment = new Comment(UUID.randomUUID().toString(), cmd.getTargetType(), cmd.getTargetId(), authorId,
                parentId, cmd.getContent());
        comment = commentRepository.save(comment);
        return CommentAssembler.toDto(comment, List.of());
    }

    @Override
    public void deleteComment(String commentId, String userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundException(commentId));
        if (!userId.equals(comment.getAuthorId())) {
            throw new AccessDeniedException("无权删除该评论");
        }
        commentRepository.deleteById(commentId);
    }

    @Override
    public List<CommentDTO> findCommentsByIds(List<String> commentIds) {
        if (commentIds == null || commentIds.isEmpty()) {
            return List.of();
        }
        List<CommentDTO> dtos = new ArrayList<>();
        Map<String, List<CommentDTO>> childrenMap = new LinkedHashMap<>();
        for (String id : commentIds) {
            Comment comment = commentRepository.findById(id)
                    .orElseThrow(() -> new CommentNotFoundException(id));
            CommentDTO dto = CommentAssembler.toDto(comment, List.of());
            if (comment.isTopLevel()) {
                dtos.add(dto);
            } else {
                childrenMap.computeIfAbsent(comment.getParentId(), k -> new ArrayList<>()).add(dto);
            }
        }
        for (CommentDTO dto : dtos) {
            List<CommentDTO> children = childrenMap.get(dto.getId());
            if (children != null && !children.isEmpty()) {
                dto = new CommentDTO(dto.getId(), dto.getTargetType(), dto.getTargetId(), dto.getAuthorId(),
                        dto.getAuthorName(), dto.getParentId(), dto.getContent(), dto.getLikeCount(), dto.getStatus(),
                        dto.getCreatedAt(), children);
            }
        }
        return dtos;
    }

    /**
     * 将扁平评论列表构建为两层嵌套树（顶层评论 + 一级回复）。
     *
     * @param comments
     *        扁平评论列表
     * @return 嵌套后的评论 DTO 列表
     */
    private List<CommentDTO> buildCommentTree(List<Comment> comments) {
        Map<String, List<CommentDTO>> childrenMap = new LinkedHashMap<>();
        List<CommentDTO> topLevel = new ArrayList<>();
        for (Comment comment : comments) {
            CommentDTO dto = CommentAssembler.toDto(comment, List.of());
            if (comment.isTopLevel()) {
                topLevel.add(dto);
            } else {
                childrenMap.computeIfAbsent(comment.getParentId(), k -> new ArrayList<>()).add(dto);
            }
        }
        return topLevel.stream().map(dto -> {
            List<CommentDTO> children = childrenMap.get(dto.getId());
            if (children == null || children.isEmpty()) {
                return dto;
            }
            return new CommentDTO(dto.getId(), dto.getTargetType(), dto.getTargetId(), dto.getAuthorId(),
                    dto.getAuthorName(), dto.getParentId(), dto.getContent(), dto.getLikeCount(), dto.getStatus(),
                    dto.getCreatedAt(), children);
        }).collect(Collectors.toList());
    }

}
