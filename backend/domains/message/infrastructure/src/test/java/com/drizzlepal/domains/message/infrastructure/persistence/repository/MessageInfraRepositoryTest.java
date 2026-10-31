package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.infrastructure.assembler.MessageInfraAssembler;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.MessageInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.MessageInfraMapper;

/** 站内消息仓储单元测试（Mockito，不依赖数据库）。 */
class MessageInfraRepositoryTest {

    private MessageInfraMapper messageMapper;
    private MessageInfraAssembler messageAssembler;
    private TokenContextProvider tokenContextProvider;
    private MessageInfraRepository repository;

    private static final String ID = "msg-1";
    private static final String RECEIVER_ID = "user-1";
    private static final String SENDER_ID = "user-2";
    private static final String CONTENT = "Hello, user!";
    private static final String TYPE = "SYSTEM";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    @BeforeEach
    void setUp() {
        messageMapper = mock(MessageInfraMapper.class);
        messageAssembler = mock(MessageInfraAssembler.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        repository = new MessageInfraRepository(messageMapper, messageAssembler, tokenContextProvider);
    }

    @Test
    void save_shouldSaveMessage() {
        MessageDomainAggregate message = new MessageDomainAggregate(ID, RECEIVER_ID, SENDER_ID, CONTENT, TYPE);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        when(messageMapper.selectById(ID)).thenReturn(null);
        when(messageAssembler.toDataObject(message)).thenReturn(new MessageInfraDataObj());

        TestIo.input("messageId", message.getId());
        TestIo.input("receiverId", message.getReceiverId());
        repository.save(message);

        verify(messageMapper).insert(any(MessageInfraDataObj.class));
        TestIo.output("insertCalled", true);
        assertTrue(true);
    }

    @Test
    void findById_shouldReturnMessageWhenExists() {
        MessageInfraDataObj dataObject = new MessageInfraDataObj();
        dataObject.setId(ID);
        dataObject.setReceiverId(RECEIVER_ID);
        dataObject.setSenderId(SENDER_ID);
        dataObject.setContent(CONTENT);
        dataObject.setType(TYPE);
        dataObject.setReadStatus(false);
        dataObject.setDeleted(false);
        when(messageMapper.selectById(ID)).thenReturn(dataObject);
        when(messageAssembler.toDomain(dataObject))
                .thenReturn(new MessageDomainAggregate(ID, RECEIVER_ID, SENDER_ID, CONTENT, TYPE));

        TestIo.input("id", ID);
        Optional<MessageDomainAggregate> result = repository.findById(ID);

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        assertEquals(CONTENT, result.get().getContent());
        TestIo.output("found", true);
        TestIo.output("content", result.get().getContent());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(messageMapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<MessageDomainAggregate> result = repository.findById(ID);

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void findByReceiverId_shouldReturnMessages() {
        MessageInfraDataObj dataObject = new MessageInfraDataObj();
        dataObject.setId(ID);
        dataObject.setReceiverId(RECEIVER_ID);
        dataObject.setContent(CONTENT);
        dataObject.setReadStatus(false);
        dataObject.setDeleted(false);
        when(messageMapper.selectList(any())).thenReturn(List.of(dataObject));
        when(messageAssembler.toDomain(dataObject))
                .thenReturn(new MessageDomainAggregate(ID, RECEIVER_ID, SENDER_ID, CONTENT, TYPE));

        TestIo.input("receiverId", RECEIVER_ID);
        List<MessageDomainAggregate> result = repository.findByReceiverId(RECEIVER_ID, false, null, 0, 10);

        assertEquals(1, result.size());
        TestIo.output("resultSize", result.size());
    }

    @Test
    void countByReceiverId_shouldReturnCount() {
        when(messageMapper.selectCount(any())).thenReturn(5L);

        TestIo.input("receiverId", RECEIVER_ID);
        long count = repository.countByReceiverId(RECEIVER_ID, false, null);

        assertEquals(5, count);
        TestIo.output("count", count);
    }

    @Test
    void markReadById_shouldMarkRead() {
        MessageInfraDataObj existed = new MessageInfraDataObj();
        existed.setId(ID);
        existed.setReceiverId(RECEIVER_ID);
        existed.setSenderId(SENDER_ID);
        existed.setContent(CONTENT);
        existed.setReadStatus(false);
        existed.setDeleted(false);
        when(messageMapper.selectById(ID)).thenReturn(existed);
        when(messageAssembler.toDomain(existed))
                .thenReturn(new MessageDomainAggregate(ID, RECEIVER_ID, SENDER_ID, CONTENT, TYPE));
        when(messageMapper.updateById(any(MessageInfraDataObj.class))).thenReturn(1);

        TestIo.input("messageId", ID);
        int updated = repository.markReadById(ID, RECEIVER_ID);

        assertEquals(1, updated);
        TestIo.output("updated", updated);
    }

    @Test
    void markAllReadByReceiverId_shouldMarkAllRead() {
        MessageInfraDataObj existed = new MessageInfraDataObj();
        existed.setId(ID);
        existed.setReceiverId(RECEIVER_ID);
        existed.setSenderId(SENDER_ID);
        existed.setContent(CONTENT);
        existed.setReadStatus(false);
        existed.setDeleted(false);
        when(messageMapper.selectList(any())).thenReturn(List.of(existed));
        when(messageAssembler.toDomain(existed))
                .thenReturn(new MessageDomainAggregate(ID, RECEIVER_ID, SENDER_ID, CONTENT, TYPE));
        when(messageMapper.updateById(any(MessageInfraDataObj.class))).thenReturn(1);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));

        TestIo.input("receiverId", RECEIVER_ID);
        int updated = repository.markAllReadByReceiverId(RECEIVER_ID);

        assertEquals(1, updated);
        TestIo.output("updated", updated);
    }

    @Test
    void deleteById_shouldSoftDelete() {
        MessageInfraDataObj dataObject = new MessageInfraDataObj();
        dataObject.setId(ID);
        dataObject.setReceiverId(RECEIVER_ID);
        dataObject.setDeleted(false);
        when(messageMapper.selectById(ID)).thenReturn(dataObject);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));

        TestIo.input("id", ID);
        repository.deleteById(ID);

        verify(messageMapper).updateById(any(MessageInfraDataObj.class));
        TestIo.output("softDeleteCalled", true);
        assertTrue(true);
    }

}
