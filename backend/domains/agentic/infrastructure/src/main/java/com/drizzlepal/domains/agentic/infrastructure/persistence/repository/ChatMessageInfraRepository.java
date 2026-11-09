package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessageDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.repository.ChatMessageRepositoryDomainRepository;
import com.drizzlepal.domains.agentic.infrastructure.assembler.ChatMessageAppInfraAssembler;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageInfraDataObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.ChatMessageInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** 消息仓储实现。 */
@Repository
public class ChatMessageInfraRepository
        extends
            BaseMybatisPlusRepository<ChatMessageInfraMapper, ChatMessageInfraDataObj>
        implements
            ChatMessageRepositoryDomainRepository,
            InfrastructureRepository {

    /** 构造消息仓储实现。 */
    public ChatMessageInfraRepository(ChatMessageInfraMapper mapper) {
        super(mapper);
    }

    @Override
    public ChatMessageDomainAggregate save(ChatMessageDomainAggregate message) {
        ChatMessageInfraDataObj messageDO = ChatMessageAppInfraAssembler.toDO(message);
        if (messageDO.getId() == null || messageDO.getId().isEmpty()) {
            messageDO.setId(java.util.UUID.randomUUID().toString());
        }
        saveOrUpdate(messageDO);
        return ChatMessageAppInfraAssembler.toDomain(messageDO);
    }

    @Override
    public Optional<ChatMessageDomainAggregate> findById(MessageIdDomainValueObj messageId) {
        return Optional.ofNullable(mapper.selectById(messageId.getValue().toString()))
                .map(ChatMessageAppInfraAssembler::toDomain);
    }

    @Override
    public List<ChatMessageDomainAggregate> findBySessionId(SessionIdDomainValueObj sessionId) {
        LambdaQueryWrapper<ChatMessageInfraDataObj> wrapper = new LambdaQueryWrapper<ChatMessageInfraDataObj>()
                .eq(ChatMessageInfraDataObj::getSessionId, sessionId.getValue().toString())
                .orderByAsc(ChatMessageInfraDataObj::getCreatedAt);
        return mapper.selectList(wrapper).stream().map(ChatMessageAppInfraAssembler::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<ChatMessageDomainAggregate> findRecentBySessionId(SessionIdDomainValueObj sessionId, int limit) {
        LambdaQueryWrapper<ChatMessageInfraDataObj> wrapper = new LambdaQueryWrapper<ChatMessageInfraDataObj>()
                .eq(ChatMessageInfraDataObj::getSessionId, sessionId.getValue().toString())
                .orderByDesc(ChatMessageInfraDataObj::getCreatedAt).last("LIMIT " + limit);
        List<ChatMessageInfraDataObj> records = mapper.selectList(wrapper);
        List<ChatMessageInfraDataObj> reversed = new java.util.ArrayList<>(records);
        java.util.Collections.reverse(reversed);
        return reversed.stream().map(ChatMessageAppInfraAssembler::toDomain).collect(Collectors.toList());
    }

    @Override
    public PageResult<ChatMessageDomainAggregate> findPageBySessionId(SessionIdDomainValueObj sessionId, int page,
            int size) {
        LambdaQueryWrapper<ChatMessageInfraDataObj> wrapper = new LambdaQueryWrapper<ChatMessageInfraDataObj>()
                .eq(ChatMessageInfraDataObj::getSessionId, sessionId.getValue().toString())
                .orderByDesc(ChatMessageInfraDataObj::getCreatedAt);

        com.baomidou.mybatisplus.core.metadata.IPage<ChatMessageInfraDataObj> pageResult = mapper
                .selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, size), wrapper);

        List<ChatMessageDomainAggregate> records = pageResult.getRecords().stream()
                .map(ChatMessageAppInfraAssembler::toDomain).collect(Collectors.toList());

        return new PageResult<>(records, pageResult.getTotal(), page, size);
    }

    @Override
    public long countBySessionId(SessionIdDomainValueObj sessionId) {
        LambdaQueryWrapper<ChatMessageInfraDataObj> wrapper = new LambdaQueryWrapper<ChatMessageInfraDataObj>()
                .eq(ChatMessageInfraDataObj::getSessionId, sessionId.getValue().toString());
        return mapper.selectCount(wrapper);
    }

    @Override
    public void deleteBySessionId(SessionIdDomainValueObj sessionId) {
        LambdaQueryWrapper<ChatMessageInfraDataObj> wrapper = new LambdaQueryWrapper<ChatMessageInfraDataObj>()
                .eq(ChatMessageInfraDataObj::getSessionId, sessionId.getValue().toString());
        mapper.delete(wrapper);
    }

    protected LambdaQueryWrapper<ChatMessageInfraDataObj> buildIdWrapper(String id) {
        return new LambdaQueryWrapper<ChatMessageInfraDataObj>().eq(ChatMessageInfraDataObj::getId, id);
    }
}
