package com.drizzlepal.domains.message.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.message.domain.exception.MessageNotFoundExceptionDomainException;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;

/** 站内消息聚合根测试。 */
class MessageTest {

    @Test
    void testMessageNotFoundExceptionIsDomain() {
        MessageNotFoundExceptionDomainException ex = new MessageNotFoundExceptionDomainException("msg-999");
        assertInstanceOf(DomainException.class, ex);
        assertInstanceOf(RuntimeException.class, ex);
    }

    @Test
    void testCreateAndMarkRead() {
        TestIo.input("messageId", "msg-001");
        TestIo.input("receiverId", "user-1");
        TestIo.input("senderId", "user-2");

        MessageDomainAggregate message = new MessageDomainAggregate("msg-001", "user-1", "user-2", "hello", "SYSTEM");

        assertNotNull(message.getId());
        assertEquals("msg-001", message.getId());
        assertEquals("user-1", message.getReceiverId());
        assertEquals("user-2", message.getSenderId());
        assertEquals("hello", message.getContent());
        assertEquals("SYSTEM", message.getType());
        assertFalse(message.getReadStatus());

        message.markRead();
        assertTrue(message.getReadStatus());

        TestIo.output("messageId", message.getId());
        TestIo.output("readStatus", message.getReadStatus());
    }

    @Test
    void testUpdateFields() {
        TestIo.input("messageId", "msg-002");
        TestIo.input("content", "updated content");

        MessageDomainAggregate message = new MessageDomainAggregate("msg-002", "user-1", "user-2", "original",
                "SYSTEM");
        message.setContent("updated content");
        message.setRelatedId("rel-100");

        assertEquals("updated content", message.getContent());
        assertEquals("rel-100", message.getRelatedId());
        assertFalse(message.isDeleted());

        TestIo.output("content", message.getContent());
        TestIo.output("relatedId", message.getRelatedId());
    }

}
