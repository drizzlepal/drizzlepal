package com.drizzlepal.domains.tag.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryRelInfraDataObjTest {

    @Test
    void gettersAndSetters_shouldRoundTripAllFields() {
        TagCategoryRelInfraDataObj obj = new TagCategoryRelInfraDataObj();
        LocalDateTime now = LocalDateTime.of(2026, 8, 12, 10, 0);
        obj.setTagId("tag-1");
        obj.setCategoryId("cat-1");
        obj.setCreatedAt(now);

        TestIo.input("tagId", obj.getTagId());
        TestIo.input("categoryId", obj.getCategoryId());
        TestIo.input("createdAt", obj.getCreatedAt());

        assertEquals("tag-1", obj.getTagId());
        assertEquals("cat-1", obj.getCategoryId());
        assertEquals(now, obj.getCreatedAt());

        TestIo.output("allFieldsSet", true);
    }

    @Test
    void defaults_shouldBeNullForAllFields() {
        TagCategoryRelInfraDataObj obj = new TagCategoryRelInfraDataObj();

        TestIo.input("tagId", obj.getTagId());
        TestIo.input("categoryId", obj.getCategoryId());
        TestIo.input("createdAt", obj.getCreatedAt());

        assertNull(obj.getTagId());
        assertNull(obj.getCategoryId());
        assertNull(obj.getCreatedAt());

        TestIo.output("defaultsNull", true);
    }
}
