package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.domain.repository.MessageRepositoryDomainRepository;
import com.drizzlepal.domains.message.infrastructure.assembler.MessageInfraAssembler;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.MessageInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.MessageInfraMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 站内消息仓储实现。 */
@Repository
public class MessageInfraRepository extends BaseMybatisPlusRepository<MessageInfraMapper, MessageInfraDataObj>
        implements MessageRepositoryDomainRepository {

    /** 消息 DO 装配器。 */
    private final MessageInfraAssembler messageDOAssembler;

    /** 令牌上下文提供者。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造站内消息仓储实现。
     *
     * @param messageMapper        消息 Mapper
     * @param messageDOAssembler   消息 DO 装配器
     * @param tokenContextProvider 令牌上下文提供者
     */
    public MessageInfraRepository(MessageInfraMapper messageMapper, MessageInfraAssembler messageDOAssembler,
            TokenContextProvider tokenContextProvider) {
        super(messageMapper);
        this.messageDOAssembler = messageDOAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    @Transactional
    public MessageDomainAggregate save(MessageDomainAggregate message) {
        MessageInfraDataObj dataObject = messageDOAssembler.toDataObject(message);
        saveOrUpdate(dataObject);
        message.setCreatedAt(dataObject.getCreatedAt());
        message.setUpdatedAt(dataObject.getUpdatedAt());
        message.setCreatedBy(dataObject.getCreatedBy());
        message.setUpdatedBy(dataObject.getUpdatedBy());
        message.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        return message;
    }

    @Override
    public Optional<MessageDomainAggregate> findById(String id) {
        return findActiveById(id).map(dataObject -> MessageInfraAssembler.toDomain(dataObject));
    }

    @Override
    public List<MessageDomainAggregate> findByReceiverId(String receiverId, Boolean readStatus, String relatedId,
            int offset, int limit) {
        LambdaQueryWrapper<MessageInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageInfraDataObj::getReceiverId, receiverId);
        wrapper.eq(MessageInfraDataObj::getDeleted, Boolean.FALSE);
        if (readStatus != null) {
            wrapper.eq(MessageInfraDataObj::getReadStatus, readStatus);
        }
        if (relatedId != null) {
            wrapper.eq(MessageInfraDataObj::getRelatedId, relatedId);
        }
        wrapper.orderByDesc(MessageInfraDataObj::getCreatedAt);
        wrapper.last("LIMIT " + limit + " OFFSET " + offset);
        return mapper.selectList(wrapper).stream().map(MessageInfraAssembler::toDomain).toList();
    }

    @Override
    public long countByReceiverId(String receiverId, Boolean readStatus, String relatedId) {
        LambdaQueryWrapper<MessageInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageInfraDataObj::getReceiverId, receiverId);
        wrapper.eq(MessageInfraDataObj::getDeleted, Boolean.FALSE);
        if (readStatus != null) {
            wrapper.eq(MessageInfraDataObj::getReadStatus, readStatus);
        }
        if (relatedId != null) {
            wrapper.eq(MessageInfraDataObj::getRelatedId, relatedId);
        }
        return mapper.selectCount(wrapper);
    }

    @Override
    public long countUnreadByReceiverId(String receiverId) {
        LambdaQueryWrapper<MessageInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageInfraDataObj::getReceiverId, receiverId);
        wrapper.eq(MessageInfraDataObj::getReadStatus, Boolean.FALSE);
        wrapper.eq(MessageInfraDataObj::getDeleted, Boolean.FALSE);
        return mapper.selectCount(wrapper);
    }

    @Override
    public int markReadById(String messageId, String receiverId) {
        MessageInfraDataObj existed = mapper.selectById(messageId);
        boolean notOwner = existed != null && !receiverId.equals(existed.getReceiverId());
        if (existed == null || Boolean.TRUE.equals(existed.getDeleted()) || notOwner) {
            return 0;
        }
        MessageInfraDataObj current = new MessageInfraDataObj();
        current.setId(existed.getId());
        current.setReceiverId(existed.getReceiverId());
        current.setSenderId(existed.getSenderId());
        current.setContent(existed.getContent());
        current.setType(existed.getType());
        current.setReadStatus(Boolean.TRUE);
        current.setRelatedId(existed.getRelatedId());
        current.setDeleted(existed.getDeleted());
        current.setCreatedBy(existed.getCreatedBy());
        current.setCreatedAt(existed.getCreatedAt());
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setUpdatedBy(operatorId);
        current.setUpdatedAt(LocalDateTime.now());
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        LocalDateTime now = LocalDateTime.now();
        beforeUpdate(existed, current, now);
        Integer rows = mapper.updateById(current);
        return rows != null ? rows : 0;
    }

    @Override
    public int markAllReadByReceiverId(String receiverId) {
        LambdaQueryWrapper<MessageInfraDataObj> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageInfraDataObj::getReceiverId, receiverId);
        wrapper.eq(MessageInfraDataObj::getReadStatus, Boolean.FALSE);
        wrapper.eq(MessageInfraDataObj::getDeleted, Boolean.FALSE);
        List<MessageInfraDataObj> list = mapper.selectList(wrapper);
        if (list.isEmpty()) {
            return 0;
        }
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        LocalDateTime now = LocalDateTime.now();
        int count = 0;
        for (MessageInfraDataObj existed : list) {
            MessageInfraDataObj current = new MessageInfraDataObj();
            current.setId(existed.getId());
            current.setReceiverId(existed.getReceiverId());
            current.setSenderId(existed.getSenderId());
            current.setContent(existed.getContent());
            current.setType(existed.getType());
            current.setReadStatus(Boolean.TRUE);
            current.setRelatedId(existed.getRelatedId());
            current.setDeleted(existed.getDeleted());
            current.setCreatedBy(existed.getCreatedBy());
            current.setCreatedAt(existed.getCreatedAt());
            current.setUpdatedBy(operatorId);
            current.setUpdatedAt(now);
            current.setDeletedBy(existed.getDeletedBy());
            current.setDeletedAt(existed.getDeletedAt());
            beforeUpdate(existed, current, now);
            Integer rows = mapper.updateById(current);
            if (rows != null && rows > 0) {
                count++;
            }
        }
        return count;
    }

    @Override
    @Transactional
    public void deleteById(String id) {
        findById(id).ifPresent(message -> {
            message.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            MessageInfraDataObj dataObject = new MessageInfraDataObj();
            dataObject.setId(message.getId());
            dataObject.setDeletedBy(message.getDeletedBy());
            dataObject.setDeletedAt(message.getDeletedAt());
            dataObject.setUpdatedAt(LocalDateTime.now());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(MessageInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(MessageInfraDataObj existed, MessageInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
