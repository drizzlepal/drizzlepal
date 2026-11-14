package com.drizzlepal.domains.agentic.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class MessageRoleTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldHaveThreeRoles() {
        MessageRoleDomainValueObj[] values = MessageRoleDomainValueObj.values();
        TestIo.input("enum", MessageRoleDomainValueObj.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
        assertEquals(MessageRoleDomainValueObj.USER, MessageRoleDomainValueObj.valueOf("USER"));
        assertEquals(MessageRoleDomainValueObj.ASSISTANT, MessageRoleDomainValueObj.valueOf("ASSISTANT"));
        assertEquals(MessageRoleDomainValueObj.SYSTEM, MessageRoleDomainValueObj.valueOf("SYSTEM"));
    }

    @Test
    void shouldParseValidValueCaseInsensitively() {
        TestIo.input("value", "user");
        TestIo.output("of-user", MessageRoleDomainValueObj.of("user").name());
        assertEquals(MessageRoleDomainValueObj.USER, MessageRoleDomainValueObj.of("user"));
        assertEquals(MessageRoleDomainValueObj.ASSISTANT, MessageRoleDomainValueObj.of("ASSISTANT"));
        assertEquals(MessageRoleDomainValueObj.SYSTEM, MessageRoleDomainValueObj.of("System"));
    }

    @Test
    void shouldReturnNullForNullOrInvalidValue() {
        TestIo.input("value", (Object) null);
        TestIo.output("of-null", "null");
        assertNull(MessageRoleDomainValueObj.of(null));
        TestIo.input("value", "INVALID");
        TestIo.output("of-invalid", "null");
        assertNull(MessageRoleDomainValueObj.of("INVALID"));
    }

    @Test
    void shouldReportRoleFlags() {
        TestIo.input("role", "USER");
        TestIo.output("isUser", MessageRoleDomainValueObj.USER.isUser());
        assertTrue(MessageRoleDomainValueObj.USER.isUser());
        assertFalse(MessageRoleDomainValueObj.USER.isAssistant());
        assertFalse(MessageRoleDomainValueObj.USER.isSystem());
        TestIo.output("isAssistant", MessageRoleDomainValueObj.ASSISTANT.isAssistant());
        assertTrue(MessageRoleDomainValueObj.ASSISTANT.isAssistant());
        assertFalse(MessageRoleDomainValueObj.ASSISTANT.isUser());
        assertFalse(MessageRoleDomainValueObj.ASSISTANT.isSystem());
        TestIo.output("isSystem", MessageRoleDomainValueObj.SYSTEM.isSystem());
        assertTrue(MessageRoleDomainValueObj.SYSTEM.isSystem());
        assertFalse(MessageRoleDomainValueObj.SYSTEM.isUser());
        assertFalse(MessageRoleDomainValueObj.SYSTEM.isAssistant());
    }

}
