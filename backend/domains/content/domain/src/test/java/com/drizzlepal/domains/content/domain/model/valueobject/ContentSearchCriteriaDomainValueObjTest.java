package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentSearchCriteriaDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructWithDefaultPublicOnlyFalse() {
        ContentSearchCriteriaDomainValueObj criteria = new ContentSearchCriteriaDomainValueObj("关键词", "u1", "NOTE", 1,
                20);
        TestIo.input("keyword", "关键词");
        TestIo.output("page", criteria.getPage());
        TestIo.output("publicOnly", criteria.isPublicOnly());
        assertEquals("关键词", criteria.getKeyword());
        assertEquals("u1", criteria.getOwnerId());
        assertEquals("NOTE", criteria.getType());
        assertEquals(1, criteria.getPage());
        assertEquals(20, criteria.getSize());
        assertFalse(criteria.isPublicOnly());
    }

    @Test
    void shouldConstructWithPublicOnlyTrue() {
        ContentSearchCriteriaDomainValueObj criteria = new ContentSearchCriteriaDomainValueObj("关键词", null, null, 2,
                10, true);
        TestIo.input("keyword", "关键词");
        TestIo.output("publicOnly", criteria.isPublicOnly());
        assertEquals(2, criteria.getPage());
        assertEquals(10, criteria.getSize());
        assertTrue(criteria.isPublicOnly());
    }

}
