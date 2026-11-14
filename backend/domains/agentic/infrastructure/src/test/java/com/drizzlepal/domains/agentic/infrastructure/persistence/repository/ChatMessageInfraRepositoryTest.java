package com.drizzlepal.domains.agentic.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.agentic.domain.model.aggregate.ChatMessageDomainAggregate;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRoleDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.dataobject.ChatMessageInfraDataObj;
import com.drizzlepal.domains.agentic.infrastructure.persistence.mapper.ChatMessageInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 消息仓储实现测试。 */
class ChatMessageInfraRepositoryTest {

    @Test
    void save_shouldGenerateIdWhenEmpty() {
        ChatMessageInfraMapper mapper = mock(ChatMessageInfraMapper.class);
        when(mapper.selectById(any())).thenReturn(null);

        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mapper);

        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("22222222-2222-2222-2222-222222222222"));
        ChatMessageDomainAggregate message = ChatMessageDomainAggregate.createUserMessage(sessionId, "你好");
        message.markCreated("user-1");

        TestIo.input("content", "你好");

        ChatMessageDomainAggregate result = repo.save(message);

        TestIo.output("resultId", result.getId().getValue().toString());
        TestIo.output("resultContent", result.getContent());

        assertNotNull(result);
        assertNotNull(result.getId().getValue());
        assertEquals("你好", result.getContent());
        verify(mapper).insert(any(ChatMessageInfraDataObj.class));
    }

    @Test
    void findById_whenExists_shouldReturnMessage() {
        ChatMessageInfraMapper mapper = mock(ChatMessageInfraMapper.class);
        ChatMessageInfraDataObj doObj = new ChatMessageInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setSessionId("22222222-2222-2222-2222-222222222222");
        doObj.setRole("USER");
        doObj.setContent("测试消息");
        doObj.setTokens(10);
        doObj.setMetadata("{}");
        doObj.setDeleted(false);
        when(mapper.selectById(eq("11111111-1111-1111-1111-111111111111"))).thenReturn(doObj);

        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mapper);

        MessageIdDomainValueObj id = new MessageIdDomainValueObj(
                UUID.fromString("11111111-1111-1111-1111-111111111111"));

        TestIo.input("messageId", id.getValue().toString());

        Optional<ChatMessageDomainAggregate> result = repo.findById(id);

        TestIo.output("found", result.isPresent());

        assertTrue(result.isPresent());
        assertEquals("测试消息", result.get().getContent());
    }

    @Test
    void findById_whenNotExists_shouldReturnEmpty() {
        ChatMessageInfraMapper mapper = mock(ChatMessageInfraMapper.class);
        when(mapper.selectById(eq("99999999-9999-9999-9999-999999999999"))).thenReturn(null);

        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mapper);

        MessageIdDomainValueObj id = new MessageIdDomainValueObj(
                UUID.fromString("99999999-9999-9999-9999-999999999999"));

        TestIo.input("messageId", id.getValue().toString());

        Optional<ChatMessageDomainAggregate> result = repo.findById(id);

        TestIo.output("found", result.isPresent());

        assertFalse(result.isPresent());
    }

    @Test
    void findBySessionId_shouldReturnMessagesForSession() {
        ChatMessageInfraMapper mapper = mock(ChatMessageInfraMapper.class);
        ChatMessageInfraDataObj doObj = new ChatMessageInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setSessionId("22222222-2222-2222-2222-222222222222");
        doObj.setRole("USER");
        doObj.setContent("消息一");
        doObj.setDeleted(false);
        when(mapper.selectList(any())).thenReturn(List.of(doObj));

        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mapper);

        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("22222222-2222-2222-2222-222222222222"));

        TestIo.input("sessionId", sessionId.getValue().toString());

        List<ChatMessageDomainAggregate> results = repo.findBySessionId(sessionId);

        TestIo.output("resultCount", results.size());

        assertEquals(1, results.size());
        assertEquals("消息一", results.get(0).getContent());
    }

    @Test
    void findRecentBySessionId_shouldReturnRecentMessages() {
        ChatMessageInfraMapper mapper = mock(ChatMessageInfraMapper.class);
        ChatMessageInfraDataObj doObj = new ChatMessageInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setSessionId("22222222-2222-2222-2222-222222222222");
        doObj.setRole("USER");
        doObj.setContent("最近消息");
        doObj.setDeleted(false);
        when(mapper.selectList(any())).thenReturn(List.of(doObj));

        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mapper);

        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("22222222-2222-2222-2222-222222222222"));

        TestIo.input("sessionId", sessionId.getValue().toString());
        TestIo.input("limit", 5);

        List<ChatMessageDomainAggregate> results = repo.findRecentBySessionId(sessionId, 5);

        TestIo.output("resultCount", results.size());

        assertEquals(1, results.size());
        assertEquals("最近消息", results.get(0).getContent());
    }

    @Test
    void findPageBySessionId_shouldReturnPagedMessages() {
        ChatMessageInfraMapper mapper = mock(ChatMessageInfraMapper.class);
        ChatMessageInfraDataObj doObj = new ChatMessageInfraDataObj();
        doObj.setId("11111111-1111-1111-1111-111111111111");
        doObj.setSessionId("22222222-2222-2222-2222-222222222222");
        doObj.setRole("USER");
        doObj.setContent("分页消息");
        doObj.setDeleted(false);
        Page<ChatMessageInfraDataObj> pageResult = new Page<>(1, 20);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mapper);

        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("22222222-2222-2222-2222-222222222222"));

        TestIo.input("sessionId", sessionId.getValue().toString());

        com.drizzlepal.domains.common.domain.repository.PageResult<ChatMessageDomainAggregate> result =
                repo.findPageBySessionId(sessionId, 1, 20);

        TestIo.output("total", result.getTotal());
        TestIo.output("recordCount", result.getRecords().size());

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
    }

    @Test
    void countBySessionId_shouldReturnCount() {
        ChatMessageInfraMapper mapper = mock(ChatMessageInfraMapper.class);
        when(mapper.selectCount(any())).thenReturn(7L);

        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mapper);

        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("22222222-2222-2222-2222-222222222222"));

        TestIo.input("sessionId", sessionId.getValue().toString());

        long count = repo.countBySessionId(sessionId);

        TestIo.output("count", count);

        assertEquals(7, count);
    }

    @Test
    void deleteBySessionId_shouldDeleteMessages() {
        ChatMessageInfraMapper mapper = mock(ChatMessageInfraMapper.class);

        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mapper);

        SessionIdDomainValueObj sessionId = new SessionIdDomainValueObj(
                UUID.fromString("22222222-2222-2222-2222-222222222222"));

        TestIo.input("sessionId", sessionId.getValue().toString());

        repo.deleteBySessionId(sessionId);

        TestIo.output("deleted", true);

        verify(mapper).delete(any());
    }

    @Test
    void buildIdWrapper_shouldReturnWrapperWithIdEq() {
        ChatMessageInfraRepository repo = new ChatMessageInfraRepository(mock(ChatMessageInfraMapper.class));

        TestIo.input("id", "11111111-1111-1111-1111-111111111111");

        LambdaQueryWrapper<ChatMessageInfraDataObj> wrapper = repo.buildIdWrapper("11111111-1111-1111-1111-111111111111");

        TestIo.output("wrapperNotNull", wrapper != null);

        assertNotNull(wrapper);
    }
}
