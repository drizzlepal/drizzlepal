package com.drizzlepal.domains.message.application.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.application.exception.AccessDeniedException;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.message.domain.exception.CommentNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.exception.InvalidNestedReplyExceptionDomainException;
import com.drizzlepal.domains.message.domain.exception.MessageNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.domain.repository.CommentLikeDomainRepository;
import com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository;
import com.drizzlepal.domains.message.domain.repository.MessageRepositoryDomainRepository;
import com.drizzlepal.domains.message.application.assembler.CommentAppAssembler;
import com.drizzlepal.domains.message.application.assembler.MessageAppAssembler;
import com.drizzlepal.domains.message.application.dto.CommentCreateAppDto;
import com.drizzlepal.domains.message.application.dto.CommentAppDto;
import com.drizzlepal.domains.message.application.dto.CommentPageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageAppDto;
import com.drizzlepal.domains.message.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.message.application.dto.MessageReadAllAppDto;
import com.drizzlepal.domains.message.application.dto.ReadAllAppDto;
import com.drizzlepal.domains.message.application.dto.SendMessageAppDto;
import com.drizzlepal.domains.message.application.dto.CommentLikeAppDto;

/** 消息与评论应用服务实现。 */
public class MessageAppServiceImpl implements MessageAppService {

    /**
     * 站内消息仓储
     */
    private final MessageRepositoryDomainRepository messageRepository;

    /**
     * 评论仓储
     */
    private final CommentRepositoryDomainRepository commentRepository;

    /**
     * 评论点赞记录仓储
     */
    private final CommentLikeDomainRepository commentLikeRepository;

    /**
     * 构造消息与评论应用服务实现。
     *
     * @param messageRepository    站内消息仓储
     * @param commentRepository    评论仓储
     * @param commentLikeRepository 评论点赞记录仓储
     */
    public MessageAppServiceImpl(MessageRepositoryDomainRepository messageRepository,
            CommentRepositoryDomainRepository commentRepository,
            CommentLikeDomainRepository commentLikeRepository) {
        this.messageRepository = messageRepository;
        this.commentRepository = commentRepository;
        this.commentLikeRepository = commentLikeRepository;
    }

    @Override
    public PageResult<MessageAppDto> listMessages(MessagePageAppDto query, String userId) {
        int offset = (query.getPage() - 1) * query.getSize();
        List<MessageDomainAggregate> messages = messageRepository.findByReceiverId(userId, query.getReadStatus(),
                query.getRelatedId(), offset, query.getSize());
        long total = messageRepository.countByReceiverId(userId, query.getReadStatus(), query.getRelatedId());
        List<MessageAppDto> dtos = messages.stream().map(MessageAppAssembler::toDto).toList();
        return new PageResult<>(dtos, total, query.getPage(), query.getSize());
    }

    @Override
    public Integer countUnread(String userId) {
        return (int) messageRepository.countUnreadByReceiverId(userId);
    }

    @Override
    public MessageAppDto markRead(String messageId, String userId) {
        MessageDomainAggregate message = messageRepository.findById(messageId)
                .orElseThrow(() -> new MessageNotFoundExceptionDomainException(messageId));
        if (!userId.equals(message.getReceiverId())) {
            throw new AccessDeniedException("无权标记该消息为已读");
        }
        message.markRead();
        int updated = messageRepository.markReadById(messageId, userId);
        if (updated == 0) {
            throw new MessageNotFoundExceptionDomainException(messageId);
        }
        return MessageAppAssembler.toDto(message);
    }

    @Override
    public ReadAllAppDto markAllRead(MessageReadAllAppDto cmd, String userId) {
        int processedCount;
        if (cmd.getMessageIds() != null && !cmd.getMessageIds().isEmpty()) {
            for (String messageId : cmd.getMessageIds()) {
                MessageDomainAggregate message = messageRepository.findById(messageId)
                        .orElseThrow(() -> new MessageNotFoundExceptionDomainException(messageId));
                if (!userId.equals(message.getReceiverId())) {
                    throw new AccessDeniedException("无权标记消息 " + messageId + " 为已读");
                }
            }
            processedCount = cmd.getMessageIds().stream()
                    .mapToInt(messageId -> messageRepository.markReadById(messageId, userId)).sum();
        } else {
            processedCount = messageRepository.markAllReadByReceiverId(userId);
        }
        return new ReadAllAppDto(true, processedCount);
    }

    @Override
    public MessageAppDto sendMessage(SendMessageAppDto cmd, String senderId) {
        MessageDomainAggregate message = new MessageDomainAggregate(
                java.util.UUID.randomUUID().toString(),
                cmd.getReceiverId(),
                senderId,
                cmd.getContent(),
                cmd.getType()
        );
        message.setRelatedId(cmd.getRelatedId());
        message = messageRepository.save(message);
        return MessageAppAssembler.toDto(message);
    }

    @Override
    public PageResult<CommentAppDto> listComments(CommentPageAppDto query) {
        int offset = (query.getPage() - 1) * query.getSize();
        // 只分页查询顶层评论，total 为顶层评论总数（不包含子回复）
        List<CommentDomainAggregate> topLevelComments = commentRepository.findTopLevelByTarget(query.getTargetType(),
                query.getTargetId(), offset, query.getSize());
        long total = commentRepository.countTopLevelByTarget(query.getTargetType(), query.getTargetId());
        // 批量查询各顶层评论的子回复并组装树
        Map<String, List<CommentAppDto>> childrenMap = new LinkedHashMap<>();
        for (CommentDomainAggregate topLevel : topLevelComments) {
            List<CommentDomainAggregate> children = commentRepository.findChildrenByParentId(topLevel.getId());
            List<CommentAppDto> childDtos = children.stream().map(child -> CommentAppAssembler.toDto(child, List.of()))
                    .toList();
            childrenMap.put(topLevel.getId(), childDtos);
        }
        List<CommentAppDto> dtos = topLevelComments.stream().map(comment -> {
            CommentAppDto dto = CommentAppAssembler.toDto(comment, List.of());
            List<CommentAppDto> children = childrenMap.get(dto.getId());
            if (children == null || children.isEmpty()) {
                return dto;
            }
            return new CommentAppDto(dto.getId(), dto.getTargetType(), dto.getTargetId(), dto.getAuthorId(),
                    dto.getAuthorName(), dto.getParentId(), dto.getContent(), dto.getLikeCount(), dto.getStatus(),
                    dto.getCreatedAt(), children);
        }).collect(Collectors.toList());
        return new PageResult<>(dtos, total, query.getPage(), query.getSize());
    }

    @Override
    public CommentAppDto createComment(CommentCreateAppDto cmd, String authorId) {
        String parentId = cmd.getParentId();
        if (parentId != null && !parentId.isBlank()) {
            CommentDomainAggregate parent = commentRepository.findById(parentId)
                    .orElseThrow(() -> new CommentNotFoundExceptionDomainException(parentId));
            if (!parent.isTopLevel()) {
                throw new InvalidNestedReplyExceptionDomainException("回复目标已是一级回复，不允许继续嵌套");
            }
        }

        CommentDomainAggregate comment = new CommentDomainAggregate(UUID.randomUUID().toString(), cmd.getTargetType(),
                cmd.getTargetId(), authorId, parentId, cmd.getContent());
        comment = commentRepository.save(comment);
        return CommentAppAssembler.toDto(comment, List.of());
    }

    @Override
    public void deleteComment(String commentId, String userId) {
        CommentDomainAggregate comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundExceptionDomainException(commentId));
        if (!userId.equals(comment.getAuthorId())) {
            throw new AccessDeniedException("无权删除该评论");
        }
        commentRepository.deleteById(commentId);
    }

    @Override
    public CommentLikeAppDto toggleCommentLike(String commentId, String userId) {
        CommentDomainAggregate comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundExceptionDomainException(commentId));
        boolean alreadyLiked = commentLikeRepository.existsByCommentIdAndUserId(commentId, userId);
        if (alreadyLiked) {
            // 取消点赞
            comment.unlike();
            commentLikeRepository.deleteByCommentIdAndUserId(commentId, userId);
        } else {
            // 点赞
            comment.like();
            commentLikeRepository.save(commentId, userId);
        }
        // 更新评论的点赞数
        commentRepository.save(comment);
        long likeCount = commentLikeRepository.countByCommentId(commentId);
        boolean liked = !alreadyLiked;
        return new CommentLikeAppDto((int) likeCount, liked);
    }

    @Override
    public List<CommentAppDto> findCommentsByIds(List<String> commentIds) {
        if (commentIds == null || commentIds.isEmpty()) {
            return List.of();
        }
        List<CommentAppDto> dtos = new ArrayList<>();
        Map<String, List<CommentAppDto>> childrenMap = new LinkedHashMap<>();
        for (String id : commentIds) {
            CommentDomainAggregate comment = commentRepository.findById(id)
                    .orElseThrow(() -> new CommentNotFoundExceptionDomainException(id));
            CommentAppDto dto = CommentAppAssembler.toDto(comment, List.of());
            if (comment.isTopLevel()) {
                dtos.add(dto);
            } else {
                childrenMap.computeIfAbsent(comment.getParentId(), k -> new ArrayList<>()).add(dto);
            }
        }
        for (CommentAppDto dto : dtos) {
            List<CommentAppDto> children = childrenMap.get(dto.getId());
            if (children != null && !children.isEmpty()) {
                dto = new CommentAppDto(dto.getId(), dto.getTargetType(), dto.getTargetId(), dto.getAuthorId(),
                        dto.getAuthorName(), dto.getParentId(), dto.getContent(), dto.getLikeCount(), dto.getStatus(),
                        dto.getCreatedAt(), children);
            }
        }
        return dtos;
    }

    /**
     * 将扁平评论列表构建为两层嵌套树（顶层评论 + 一级回复）。
     *
     * @param comments 扁平评论列表
     * @return 嵌套后的评论 DTO 列表
     */
    private List<CommentAppDto> buildCommentTree(List<CommentDomainAggregate> comments) {
        Map<String, List<CommentAppDto>> childrenMap = new LinkedHashMap<>();
        List<CommentAppDto> topLevel = new ArrayList<>();
        for (CommentDomainAggregate comment : comments) {
            CommentAppDto dto = CommentAppAssembler.toDto(comment, List.of());
            if (comment.isTopLevel()) {
                topLevel.add(dto);
            } else {
                childrenMap.computeIfAbsent(comment.getParentId(), k -> new ArrayList<>()).add(dto);
            }
        }
        return topLevel.stream().map(dto -> {
            List<CommentAppDto> children = childrenMap.get(dto.getId());
            if (children == null || children.isEmpty()) {
                return dto;
            }
            return new CommentAppDto(dto.getId(), dto.getTargetType(), dto.getTargetId(), dto.getAuthorId(),
                    dto.getAuthorName(), dto.getParentId(), dto.getContent(), dto.getLikeCount(), dto.getStatus(),
                    dto.getCreatedAt(), children);
        }).collect(Collectors.toList());
    }

}
