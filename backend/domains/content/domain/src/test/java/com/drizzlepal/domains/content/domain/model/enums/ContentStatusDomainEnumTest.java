package com.drizzlepal.domains.content.domain.model.enums;

import com.drizzlepal.domains.common.domain.model.enums.DomainEnum;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentStatusDomainEnumTest implements DomainEnum {

    @Test
    void shouldHaveThreeStatuses() {
        ContentStatusDomainEnum[] values = ContentStatusDomainEnum.values();
        TestIo.input("enum", ContentStatusDomainEnum.class.getSimpleName());
        TestIo.output("count", values.length);
        assertEquals(3, values.length);
        assertEquals(ContentStatusDomainEnum.DRAFT, ContentStatusDomainEnum.valueOf("DRAFT"));
        assertEquals(ContentStatusDomainEnum.PUBLISHED, ContentStatusDomainEnum.valueOf("PUBLISHED"));
        assertEquals(ContentStatusDomainEnum.ARCHIVED, ContentStatusDomainEnum.valueOf("ARCHIVED"));
    }

    @Test
    void shouldThrowForInvalidValue() {
        TestIo.input("value", "INVALID");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> ContentStatusDomainEnum.valueOf("INVALID"));
    }

}
