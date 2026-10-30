package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessageDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.infrastructure.assembler.ChatMessageAppAssembler;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageDO;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.ChatMessageMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** 消息仓储实现。 */
@Repository
public class ChatMessageRepositoryImpl extends BaseMybatisPlusRepository<ChatMessageMapper, ChatMessageDO>
        implements ChatMessageRepositoryDomainRepository {

    public ChatMessageRepositoryImpl(ChatMessageMapper mapper) {
        super(mapper);
    }

    @Override
    public ChatMessageDomainAggregate save(ChatMessageDomainAggregate message) {
        ChatMessageDO messageDO = ChatMessageAppAssembler.toDO(message);
        if (messageDO.getId() == null || messageDO.getId().isEmpty()) {
            messageDO.setId(java.util.UUID.randomUUID().toString());
        }
        saveOrUpdate(messageDO);
        return ChatMessageAppAssembler.toDomain(messageDO);
    }

    @Override
    public Optional<ChatMessageDomainAggregate> findById(MessageIdDomainValueObj messageId) {
        return Optional.ofNullable(mapper.selectById(messageId.getValue().toString()))
                .map(ChatMessageAppAssembler::toDomain);
    }

    @Override
    public List<ChatMessageDomainAggregate> findBySessionId(SessionIdDomainValueObj sessionId) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString())
                .orderByAsc(ChatMessageDO::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(ChatMessageAppAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<ChatMessageDomainAggregate> findRecentBySessionId(SessionIdDomainValueObj sessionId, int limit) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString())
                .orderByDesc(ChatMessageDO::getCreatedAt).last("LIMIT " + limit);
        List<ChatMessageDO> records = mapper.selectList(wrapper);
        List<ChatMessageDO> reversed = new java.util.ArrayList<>(records);
        java.util.Collections.reverse(reversed);
        return reversed.stream().map(ChatMessageAppAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public PageResult<ChatMessageDomainAggregate> findPageBySessionId(SessionIdDomainValueObj sessionId, int page, int size) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString())
                .orderByDesc(ChatMessageDO::getCreatedAt);

        com.baomidou.mybatisplus.core.metadata.IPage<ChatMessageDO> pageResult = mapper
                .selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size), wrapper);

        List<ChatMessageDomainAggregate> records = pageResult.getRecords().stream().map(ChatMessageAppAssembler::toDomain)
                .collect(Collectors.toList());

        return new PageResult<>(records, pageResult.getTotal(), page, size);
    }

    @Override
    public long countBySessionId(SessionIdDomainValueObj sessionId) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString());
        return mapper.selectCount(wrapper);
    }

    @Override
    public void deleteBySessionId(SessionIdDomainValueObj sessionId) {
        LambdaQueryWrapper<ChatMessageDO> wrapper = new LambdaQueryWrapper<ChatMessageDO>()
                .eq(ChatMessageDO::getSessionId, sessionId.getValue().toString());
        mapper.delete(wrapper);
    }

    protected LambdaQueryWrapper<ChatMessageDO> buildIdWrapper(String id) {
        return new LambdaQueryWrapper<ChatMessageDO>().eq(ChatMessageDO::getId, id);
    }
}
