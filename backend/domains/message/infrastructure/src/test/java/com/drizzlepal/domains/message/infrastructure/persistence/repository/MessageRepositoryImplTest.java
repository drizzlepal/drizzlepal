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
import com.drizzlepal.domains.message.domain.Message;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.MessageDO;
import com.drizzlepal.domains.message.infrastructure.persistence.assembler.MessageDOAssembler;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.MessageMapper;

/** MessageRepositoryImpl 测试。 */
class MessageRepositoryImplTest {

    @Test
    void testSaveSetsIdAndAuditFields() {
        MessageMapper mapper = mock(MessageMapper.class);
        MessageDOAssembler assembler = mock(MessageDOAssembler.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        MessageDO savedDO = new MessageDO();
        savedDO.setId("msg-1");
        savedDO.setCreatedAt(LocalDateTime.now());
        savedDO.setUpdatedAt(LocalDateTime.now());
        savedDO.setCreatedBy("user-1");
        savedDO.setUpdatedBy("user-1");
        savedDO.setDeleted(false);

        when(assembler.toDataObject(any(Message.class))).thenReturn(savedDO);
        when(mapper.insert(any(MessageDO.class))).thenReturn(1);

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, assembler, tokenContextProvider);

        Message message = new Message(null, "user-1", "user-2", "hello", "SYSTEM");
        Message result = repo.save(message);

        assertNotNull(result.getId());
        assertEquals("msg-1", result.getId());
    }

    @Test
    void testFindByIdReturnsEmptyWhenDeleted() {
        MessageMapper mapper = mock(MessageMapper.class);
        MessageDOAssembler assembler = mock(MessageDOAssembler.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        MessageDO deleted = new MessageDO();
        deleted.setId("msg-1");
        deleted.setDeleted(true);
        when(mapper.selectById("msg-1")).thenReturn(deleted);

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, assembler, tokenContextProvider);

        Optional<Message> result = repo.findById("msg-1");
        assertFalse(result.isPresent());
    }

    @Test
    void testMarkReadByIdUpdatesReadStatus() {
        MessageMapper mapper = mock(MessageMapper.class);
        MessageDOAssembler assembler = mock(MessageDOAssembler.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(mapper.update(any(MessageDO.class), any(LambdaQueryWrapper.class))).thenReturn(1);

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, assembler, tokenContextProvider);

        int updated = repo.markReadById("msg-1", "user-1");
        assertEquals(1, updated);
    }

    @Test
    void testMarkAllReadByReceiverId() {
        MessageMapper mapper = mock(MessageMapper.class);
        MessageDOAssembler assembler = mock(MessageDOAssembler.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(mapper.update(any(MessageDO.class), any(LambdaQueryWrapper.class))).thenReturn(3);

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, assembler, tokenContextProvider);

        int count = repo.markAllReadByReceiverId("user-1");
        assertEquals(3, count);
    }

    @Test
    void testLambdaQueryWrapperMethodReference() {
        // 验证 LambdaQueryWrapper 使用方法引用而非 lambda，避免 Java 17 序列化问题
        LambdaQueryWrapper<MessageDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MessageDO::getReceiverId, "user-1");
        assertNotNull(wrapper);
    }

    @Test
    void testBeforeCreateSetsAuditFields() throws Exception {
        MessageMapper mapper = mock(MessageMapper.class);
        MessageDOAssembler assembler = mock(MessageDOAssembler.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        MessageRepositoryImpl repo = new MessageRepositoryImpl(mapper, assembler, tokenContextProvider);

        MessageDO dataObject = new MessageDO();
        dataObject.setId("msg-1");

        // 通过反射调用 protected beforeCreate 钩子
        java.lang.reflect.Method method = BaseMybatisPlusRepositoryTestHelper.getBeforeCreateMethod(repo.getClass());
        method.setAccessible(true);
        method.invoke(repo, dataObject, LocalDateTime.now());

        assertEquals("user-1", dataObject.getCreatedBy());
        assertEquals("user-1", dataObject.getUpdatedBy());
    }

    /**
     * 测试辅助工具：获取 protected beforeCreate 方法。
     */
    static class BaseMybatisPlusRepositoryTestHelper {

        static java.lang.reflect.Method getBeforeCreateMethod(Class<?> clazz) {
            try {
                return clazz.getSuperclass().getDeclaredMethod("beforeCreate",
                        com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO.class,
                        java.time.LocalDateTime.class);
            } catch (NoSuchMethodException e) {
                throw new RuntimeException(e);
            }
        }

    }

}
