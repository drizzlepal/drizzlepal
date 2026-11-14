package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagInfoDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "重要", List.of("cat-1", "cat-2"), "#ff0000",
                "重要标签");
        TestIo.input("id", "tag-1");
        TestIo.output("categoryIds", tag.getCategoryIds());
        assertEquals("tag-1", tag.getId());
        assertEquals("重要", tag.getName());
        assertEquals(List.of("cat-1", "cat-2"), tag.getCategoryIds());
        assertEquals("#ff0000", tag.getColor());
        assertEquals("重要标签", tag.getDescription());
    }

    @Test
    void shouldDefaultNullCategoryIdsToEmptyList() {
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "标签", null, null, null);
        TestIo.input("categoryIds", "null");
        TestIo.output("categoryIds", tag.getCategoryIds());
        assertEquals(List.of(), tag.getCategoryIds());
        assertNull(tag.getColor());
        assertNull(tag.getDescription());
    }

    @Test
    void shouldCopyCategoryIdsDefensively() {
        List<String> mutable = new java.util.ArrayList<>(List.of("cat-1"));
        TagInfoDomainValueObj tag = new TagInfoDomainValueObj("tag-1", "标签", mutable, null, null);
        mutable.add("cat-2");
        TestIo.input("categoryIds", mutable.size());
        TestIo.output("categoryIdsAfterMutation", tag.getCategoryIds());
        assertEquals(List.of("cat-1"), tag.getCategoryIds());
    }

}
