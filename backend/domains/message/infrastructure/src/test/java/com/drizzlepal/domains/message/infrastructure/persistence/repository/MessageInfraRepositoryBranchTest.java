package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.MessageInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.MessageInfraMapper;

/**
 * {@link MessageInfraRepository} 分支补充测试：空结果、非本人、已删除、更新返回 null 等路径。
 */
class MessageInfraRepositoryBranchTest {

    private static final String ID = "msg-1";
    private static final String RECEIVER_ID = "user-1";
    private static final String SENDER_ID = "user-2";
    private static final String CONTENT = "Hello, user!";
    private static final String TYPE = "SYSTEM";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private MessageInfraMapper mapper;
    private TokenContextProvider tokenContextProvider;
    private MessageInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(MessageInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("admin"));
        repository = new MessageInfraRepository(mapper, null, tokenContextProvider);
    }

    @Test
    void findByReceiverId_nullFiltersWithRelatedId_shouldQuery() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject()));

        TestIo.input("relatedId", "rel-1");
        List<MessageDomainAggregate> result = repository.findByReceiverId(RECEIVER_ID, null, "rel-1", 0, 10);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void countByReceiverId_nullFiltersWithRelatedId_shouldQuery() {
        when(mapper.selectCount(any())).thenReturn(2L);

        TestIo.input("relatedId", "rel-1");
        long count = repository.countByReceiverId(RECEIVER_ID, null, "rel-1");

        TestIo.output("count", count);
        assertEquals(2L, count);
    }

    @Test
    void markReadById_missing_shouldReturnZero() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("messageId", "missing");
        int updated = repository.markReadById("missing", RECEIVER_ID);

        TestIo.output("updated", updated);
        assertEquals(0, updated);
    }

    @Test
    void markReadById_deleted_shouldReturnZero() {
        MessageInfraDataObj existed = dataObject();
        existed.setDeleted(true);
        when(mapper.selectById(ID)).thenReturn(existed);

        TestIo.input("messageId", ID);
        int updated = repository.markReadById(ID, RECEIVER_ID);

        TestIo.output("updated", updated);
        assertEquals(0, updated);
    }

    @Test
    void markReadById_notOwner_shouldReturnZero() {
        when(mapper.selectById(ID)).thenReturn(dataObject());

        TestIo.input("receiverId", "other-user");
        int updated = repository.markReadById(ID, "other-user");

        TestIo.output("updated", updated);
        assertEquals(0, updated);
    }

    @Test
    void markAllReadByReceiverId_emptyList_shouldReturnZero() {
        when(mapper.selectList(any())).thenReturn(List.of());

        TestIo.input("receiverId", RECEIVER_ID);
        int updated = repository.markAllReadByReceiverId(RECEIVER_ID);

        TestIo.output("updated", updated);
        assertEquals(0, updated);
    }

    @Test
    void deleteById_missing_shouldNotUpdate() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        repository.deleteById("missing");

        TestIo.output("updated", false);
        verify(mapper, never()).updateById(any(MessageInfraDataObj.class));
    }

    @Test
    void save_existing_shouldUpdate() {
        MessageDomainAggregate message = new MessageDomainAggregate(ID, RECEIVER_ID, SENDER_ID, CONTENT, TYPE);
        when(mapper.selectById(ID)).thenReturn(dataObject());

        TestIo.input("messageId", ID);
        repository.save(message);

        TestIo.output("updated", true);
        verify(mapper).updateById(any(MessageInfraDataObj.class));
    }

    private MessageInfraDataObj dataObject() {
        MessageInfraDataObj dataObject = new MessageInfraDataObj();
        dataObject.setId(ID);
        dataObject.setReceiverId(RECEIVER_ID);
        dataObject.setSenderId(SENDER_ID);
        dataObject.setContent(CONTENT);
        dataObject.setType(TYPE);
        dataObject.setReadStatus(false);
        dataObject.setDeleted(false);
        dataObject.setCreatedAt(NOW);
        return dataObject;
    }
}
