package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.message.domain.Message;
import com.drizzlepal.domains.message.domain.port.MessageRepository;
import com.drizzlepal.domains.message.infrastructure.persistence.assembler.MessageDOAssembler;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.MessageDO;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.MessageMapper;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;

/** 站内消息仓储实现。 */
@Repository
public class MessageRepositoryImpl extends BaseMybatisPlusRepository<MessageMapper, MessageDO>
        implements MessageRepository {

    private final MessageDOAssembler messageDOAssembler;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造站内消息仓储实现。
     *
     * @param messageMapper
     *        消息 Mapper
     * @param messageDOAssembler
     *        消息 DO 装配器
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public MessageRepositoryImpl(MessageMapper messageMapper, MessageDOAssembler messageDOAssembler,
            TokenContextProvider tokenContextProvider) {
        super(messageMapper);
        this.messageDOAssembler = messageDOAssembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    @Transactional
    public Message save(Message message) {
        MessageDO dataObject = messageDOAssembler.toDataObject(message);
        saveOrUpdate(dataObject);
        message.setId(dataObject.getId());
        message.setCreatedAt(dataObject.getCreatedAt());
        message.setUpdatedAt(dataObject.getUpdatedAt());
        message.setCreatedBy(dataObject.getCreatedBy());
        message.setUpdatedBy(dataObject.getUpdatedBy());
        message.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        return message;
    }

    @Override
    public Optional<Message> findById(String id) {
        return findActiveById(id).map(dataObject -> messageDOAssembler.toDomain(dataObject));
    }

    @Override
    public List<Message> findByReceiverId(String receiverId, Boolean readStatus, String relatedId, int offset,
            int limit) {
        LambdaQueryWrapper<MessageDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageDO::getReceiverId, receiverId);
        wrapper.eq(MessageDO::getDeleted, Boolean.FALSE);
        if (readStatus != null) {
            wrapper.eq(MessageDO::getReadStatus, readStatus);
        }
        if (relatedId != null) {
            wrapper.eq(MessageDO::getRelatedId, relatedId);
        }
        wrapper.orderByDesc(MessageDO::getCreatedAt);
        wrapper.last("LIMIT " + limit + " OFFSET " + offset);
        return mapper.selectList(wrapper).stream()
                .map(messageDOAssembler::toDomain).toList();
    }

    @Override
    public long countByReceiverId(String receiverId, Boolean readStatus, String relatedId) {
        LambdaQueryWrapper<MessageDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageDO::getReceiverId, receiverId);
        wrapper.eq(MessageDO::getDeleted, Boolean.FALSE);
        if (readStatus != null) {
            wrapper.eq(MessageDO::getReadStatus, readStatus);
        }
        if (relatedId != null) {
            wrapper.eq(MessageDO::getRelatedId, relatedId);
        }
        return mapper.selectCount(wrapper);
    }

    @Override
    public int markReadById(String messageId, String receiverId) {
        MessageDO dataObject = new MessageDO();
        dataObject.setId(messageId);
        dataObject.setReadStatus(Boolean.TRUE);
        dataObject.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        dataObject.setUpdatedAt(LocalDateTime.now());
        LambdaQueryWrapper<MessageDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageDO::getId, messageId);
        wrapper.eq(MessageDO::getReceiverId, receiverId);
        wrapper.eq(MessageDO::getDeleted, Boolean.FALSE);
        return mapper.update(dataObject, wrapper);
    }

    @Override
    public int markAllReadByReceiverId(String receiverId) {
        MessageDO dataObject = new MessageDO();
        dataObject.setReadStatus(Boolean.TRUE);
        dataObject.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        dataObject.setUpdatedAt(LocalDateTime.now());
        LambdaQueryWrapper<MessageDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageDO::getReceiverId, receiverId);
        wrapper.eq(MessageDO::getReadStatus, Boolean.FALSE);
        wrapper.eq(MessageDO::getDeleted, Boolean.FALSE);
        return mapper.update(dataObject, wrapper);
    }

    @Override
    @Transactional
    public void deleteById(String id) {
        findById(id).ifPresent(message -> {
            message.markDeleted(tokenContextProvider.getUserId().orElse(null));
            MessageDO dataObject = new MessageDO();
            dataObject.setId(message.getId());
            dataObject.setDeletedBy(message.getDeletedBy());
            dataObject.setDeletedAt(message.getDeletedAt());
            dataObject.setUpdatedAt(LocalDateTime.now());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(MessageDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(MessageDO existed, MessageDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
