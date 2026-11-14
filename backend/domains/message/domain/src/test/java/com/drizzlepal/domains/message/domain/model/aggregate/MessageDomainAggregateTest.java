package com.drizzlepal.domains.message.domain.model.aggregate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

/** 站内消息聚合根测试。 */
class MessageDomainAggregateTest implements DomainAggregate {

    @Test
    void shouldConstructWithInitialReadStatusFalse() {
        TestIo.input("messageId", "msg-001");
        MessageDomainAggregate message = new MessageDomainAggregate("msg-001", "user-1", "user-2", "hello", "SYSTEM");
        TestIo.output("readStatus", message.getReadStatus());
        assertEquals("msg-001", message.getId());
        assertEquals("user-1", message.getReceiverId());
        assertEquals("user-2", message.getSenderId());
        assertEquals("hello", message.getContent());
        assertEquals("SYSTEM", message.getType());
        assertEquals(Boolean.FALSE, message.getReadStatus());
        assertNull(message.getRelatedId());
        assertFalse(message.isDeleted());
        assertTrue(message.isActive());
    }

    @Test
    void shouldExposeAllSetters() {
        TestIo.input("receiverId", "user-9");
        MessageDomainAggregate message = new MessageDomainAggregate("msg-002", "user-1", "user-2", "original", "SYSTEM");
        message.setReceiverId("user-9");
        message.setSenderId("user-8");
        message.setContent("updated");
        message.setType("NOTICE");
        message.setReadStatus(Boolean.TRUE);
        message.setRelatedId("rel-100");
        TestIo.output("relatedId", message.getRelatedId());
        assertEquals("user-9", message.getReceiverId());
        assertEquals("user-8", message.getSenderId());
        assertEquals("updated", message.getContent());
        assertEquals("NOTICE", message.getType());
        assertEquals(Boolean.TRUE, message.getReadStatus());
        assertEquals("rel-100", message.getRelatedId());
    }

    @Test
    void shouldMarkReadAndRecordUpdater() {
        TestIo.input("operatorId", "admin-1");
        MessageDomainAggregate message = new MessageDomainAggregate("msg-003", "user-1", "user-2", "hello", "SYSTEM");
        message.setUpdatedBy("admin-1");
        message.markRead();
        TestIo.output("readStatus", message.getReadStatus());
        TestIo.output("updatedBy", message.getUpdatedBy());
        assertEquals(Boolean.TRUE, message.getReadStatus());
        assertEquals("admin-1", message.getUpdatedBy());
        assertNotNull(message.getUpdatedAt());
    }

    @Test
    void shouldSupportAuditableLifecycle() {
        TestIo.input("operatorId", "admin-2");
        MessageDomainAggregate message = new MessageDomainAggregate("msg-004", "user-1", "user-2", "hello", "SYSTEM");
        message.markCreated("admin-2");
        assertEquals("admin-2", message.getCreatedBy());
        assertNotNull(message.getCreatedAt());
        message.setUpdatedBy("admin-3");
        assertEquals("admin-3", message.getUpdatedBy());
        message.setCreatedBy("admin-0");
        assertEquals("admin-0", message.getCreatedBy());
        message.setDeletedBy("admin-4");
        assertEquals("admin-4", message.getDeletedBy());
        LocalDateTime time = LocalDateTime.of(2026, 1, 1, 0, 0);
        message.setCreatedAt(time);
        message.setUpdatedAt(time);
        message.setDeletedAt(time);
        assertEquals(time, message.getCreatedAt());
        assertEquals(time, message.getUpdatedAt());
        assertEquals(time, message.getDeletedAt());
        message.setDeleted(true);
        TestIo.output("deleted", message.isDeleted());
        assertTrue(message.isDeleted());
        assertFalse(message.isActive());
    }

}
