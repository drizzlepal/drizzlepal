package com.drizzlepal.domains.schedule.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagInfoDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "标签一", List.of("cat-1", "cat-2"), "#FF0000",
                "描述");
        TestIo.input("id", "tag-1");
        TestIo.output("name", tag.getName());
        assertEquals("tag-1", tag.getId());
        assertEquals("标签一", tag.getName());
        assertEquals(List.of("cat-1", "cat-2"), tag.getCategoryIds());
        assertEquals("#FF0000", tag.getColor());
        assertEquals("描述", tag.getDescription());
    }

    @Test
    void shouldNormalizeNullCategoryIdsToEmptyList() {
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-2", "标签二", null, null, null);
        TestIo.input("id", "tag-2");
        TestIo.output("categoryIds", tag.getCategoryIds());
        assertTrue(tag.getCategoryIds().isEmpty());
    }

}
