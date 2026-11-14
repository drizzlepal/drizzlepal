package com.drizzlepal.domains.tool.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TagInfoTestDomainValueObj implements DomainValueObject {

    @Test
    void shouldConstructWithCategoryIdsAndExposeGetters() {
        List<String> categoryIds = List.of("cat-1", "cat-2");
        TestIo.input("id", "tag-1");
        TagInfoDomainValueObj tagInfo = new TagInfoDomainValueObj("tag-1", "Java", categoryIds, "#FF0000", "标签描述");
        TestIo.output("name", tagInfo.getName());
        assertEquals("tag-1", tagInfo.getId());
        assertEquals("Java", tagInfo.getName());
        assertEquals(categoryIds, tagInfo.getCategoryIds());
        assertEquals("#FF0000", tagInfo.getColor());
        assertEquals("标签描述", tagInfo.getDescription());
    }

    @Test
    void shouldDefaultCategoryIdsToEmptyWhenNull() {
        TestIo.input("categoryIds", (Object) null);
        TagInfoDomainValueObj tagInfo = new TagInfoDomainValueObj("tag-2", "Java", null, null, null);
        TestIo.output("categoryIdsSize", tagInfo.getCategoryIds().size());
        assertTrue(tagInfo.getCategoryIds().isEmpty());
        assertNull(tagInfo.getColor());
        assertNull(tagInfo.getDescription());
    }

    @Test
    void shouldExposeUnmodifiableCategoryIdsCopy() {
        List<String> source = new java.util.ArrayList<>(List.of("cat-1"));
        TestIo.input("categoryIds", "cat-1");
        TagInfoDomainValueObj tagInfo = new TagInfoDomainValueObj("tag-3", "Java", source, null, null);
        source.add("cat-2");
        TestIo.output("categoryIds", tagInfo.getCategoryIds().toString());
        assertEquals(List.of("cat-1"), tagInfo.getCategoryIds());
        assertThrows(UnsupportedOperationException.class, () -> tagInfo.getCategoryIds().add("hack"));
    }

}
