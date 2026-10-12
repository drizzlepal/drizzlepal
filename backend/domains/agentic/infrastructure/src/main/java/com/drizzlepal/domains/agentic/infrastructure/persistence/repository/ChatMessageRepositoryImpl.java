package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessage;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepository;
import com.drizzlepal.domains.agentic.infrastructure.persistence.assembler.ChatMessageAssembler;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageDO;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.ChatMessageMapper;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** 消息仓储实现。 */
@Repository
public class ChatMessageRepositoryImpl extends BaseMybatisPlusRepository<ChatMessageMapper, ChatMessageDO> implements ChatMessageRepository {

    public ChatMessageRepositoryImpl(ChatMessageMapper mapper) {
        super(mapper);
    }

    @Override
    public ChatMessage save(ChatMessage message) {
        ChatMessageDO messageDO = ChatMessageAssembler.toDO(message);
        if (messageDO.getId() == null || messageDO.getId().isEmpty()) {
            messageDO.setId(java.util.UUID.randomUUID().toString());
        }
        saveOrUpdate(messageDO);
        return ChatMessageAssembler.toDomain(messageDO);
    }

    @Override
    public Optional<ChatMessage> findById(MessageId messageId) {
        return Optional.ofNullable(mapper.selectById(messageId.getValue().toString()))
                .map(ChatMessageAssembler::toDomain);
    }

    @Override
    public List<ChatMessage> findBySessionId(SessionId sessionId) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString())
                .orderByAsc(ChatMessageDO::getCreatedAt);
        return mapper.selectList(wrapper).stream()
                .map(ChatMessageAssembler::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<ChatMessage> findRecentBySessionId(SessionId sessionId, int limit) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString())
                .orderByDesc(ChatMessageDO::getCreatedAt)
                .last("LIMIT " + limit);
        List<ChatMessageDO> records = mapper.selectList(wrapper);
        // 倒序查出后反转为正序
        List<ChatMessageDO> reversed = new java.util.ArrayList<>(records);
        java.util.Collections.reverse(reversed);
        return reversed.stream()
                .map(ChatMessageAssembler::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public PageResult<ChatMessage> findPageBySessionId(SessionId sessionId, int page, int size) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString())
                .orderByDesc(ChatMessageDO::getCreatedAt);

        com.baomidou.mybatisplus.core.metadata.IPage<ChatMessageDO> pageResult = mapper.selectPage(
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size),
                wrapper
        );

        List<ChatMessage> records = pageResult.getRecords().stream()
                .map(ChatMessageAssembler::toDomain)
                .collect(Collectors.toList());

        return new com.drizzlepal.domains.common.domain.structure.PageResult<>(
                records, pageResult.getTotal(), page, size);
    }

    @Override
    public long countBySessionId(SessionId sessionId) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString());
        return mapper.selectCount(wrapper);
    }

    @Override
    public void deleteBySessionId(SessionId sessionId) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString());
        mapper.delete(wrapper);
    }

    protected LambdaQueryWrapper<ChatMessageDO> buildIdWrapper(String id) {
        return new LambdaQueryWrapper<ChatMessageDO>().eq(ChatMessageDO::getId, id);
    }
}