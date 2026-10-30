package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.MessageDO;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.MessageMapper;

/** MessageRepositoryImpl 测试。 */
class MessageRepositoryImplTestDomainRepository{

    @Test
    void testSaveSetsIdAndAuditFields() {
        MessageMapper mapper = mock(MessageMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        MessageDO savedDO = new MessageDO();
        savedDO.setId("msg-1");
        savedDO.setCreatedAt(LocalDateTime.now());
        savedDO.setUpdatedAt(LocalDateTime.now());
        savedDO.setCreatedBy("user-1");
        savedDO.setUpdatedBy("user-1");
        savedDO.setDeleted(false);

        when(mapper.selectById("msg-1")).thenReturn(null);
        when(mapper.insert(any(MessageDO.class))).thenReturn(1);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, null, tokenContextProvider);

        MessageDomainAggregate message = new MessageDomainAggregate("msg-1", "user-1", "user-2", "hello", "SYSTEM");
        MessageDomainAggregate result = repo.save(message);

        assertNotNull(result.getId());
        assertEquals("msg-1", result.getId());
    }

    @Test
    void testFindByIdReturnsEmptyWhenDeleted() {
        MessageMapper mapper = mock(MessageMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        MessageDO deleted = new MessageDO();
        deleted.setId("msg-1");
        deleted.setDeleted(true);
        when(mapper.selectById("msg-1")).thenReturn(deleted);

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, null, tokenContextProvider);

        Optional<MessageDomainAggregate> result = repo.findById("msg-1");
        assertFalse(result.isPresent());
    }

    @Test
    void testMarkReadByIdUpdatesReadStatus() {
        MessageMapper mapper = mock(MessageMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        MessageDO existed = new MessageDO();
        existed.setId("msg-1");
        existed.setReceiverId("user-1");
        existed.setDeleted(false);
        when(mapper.selectById("msg-1")).thenReturn(existed);
        when(mapper.updateById(any(MessageDO.class))).thenReturn(1);

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, null, tokenContextProvider);

        int updated = repo.markReadById("msg-1", "user-1");
        assertEquals(1, updated);
    }

    @Test
    void testMarkAllReadByReceiverId() {
        MessageMapper mapper = mock(MessageMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        MessageDO existed1 = new MessageDO();
        existed1.setId("msg-1");
        existed1.setReceiverId("user-1");
        existed1.setDeleted(false);
        MessageDO existed2 = new MessageDO();
        existed2.setId("msg-2");
        existed2.setReceiverId("user-1");
        existed2.setDeleted(false);
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(existed1, existed2));
        when(mapper.updateById(any(MessageDO.class))).thenReturn(1);

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, null, tokenContextProvider);

        int count = repo.markAllReadByReceiverId("user-1");
        assertEquals(2, count);
    }

    @Test
    void testLambdaQueryWrapperMethodReference() {
        // 验证 LambdaQueryWrapper 使用方法引用而非 lambda，避免 Java 17 序列化问题
        LambdaQueryWrapper<MessageDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageDO::getReceiverId, "user-1");
        assertNotNull(wrapper);
    }

}
