package com.drizzlepal.domains.tag.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagInfraDataObj;

import static org.junit.jupiter.api.Assertions.*;

class TagInfraAssemblerTest {

    @Test
    void toDomain_shouldReturnNullWhenDataObjectIsNull() {
        TagInfraAssembler assembler = new TagInfraAssembler();

        TestIo.input("dataObject", null);

        assertNull(assembler.toDomain((TagInfraDataObj) null));

        TestIo.output("nullResult", true);
    }

    @Test
    void toDomain_shouldReturnNullWhenDataObjectNullWithCategories() {
        TagInfraAssembler assembler = new TagInfraAssembler();

        TestIo.input("dataObject", null);
        TestIo.input("categoryIds", Set.of(new TagCategoryIdDomainValueObj("c1")));

        assertNull(assembler.toDomain(null, Set.of(new TagCategoryIdDomainValueObj("c1"))));

        TestIo.output("nullResultWithCategories", true);
    }

    @Test
    void toDomain_shouldReturnNullWhenDataObjectNullFullArgs() {
        TagInfraAssembler assembler = new TagInfraAssembler();

        TestIo.input("dataObject", null);
        TestIo.input("aliases", List.of("alias"));
        TestIo.input("usageCount", 0);

        assertNull(assembler.toDomain(null, Set.of(), Set.of("alias"), 0));

        TestIo.output("nullResultFullArgs", true);
    }

    @Test
    void toDomain_shouldMapDataObjectToDomainAggregate() {
        TagInfraAssembler assembler = new TagInfraAssembler();
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId("tag-1");
        dataObject.setName("Java");
        dataObject.setSlug("java");
        dataObject.setColor("#fff000");
        dataObject.setDescription("desc");
        dataObject.setBuiltIn(false);
        dataObject.setUsageCount(3);
        dataObject.setDeleted(false);
        dataObject.setCreatedBy("admin");
        dataObject.setUpdatedBy("admin");
        dataObject.setCreatedAt(LocalDateTime.of(2026, 8, 12, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));

        TestIo.input("tagId", dataObject.getId());
        TestIo.input("tagName", dataObject.getName());

        TagDomainAggregate tag = assembler.toDomain(dataObject, Set.of(), Set.of("alias-1"), 3);

        assertEquals("tag-1", tag.getId().getValue());
        assertEquals("Java", tag.getName());
        assertEquals("java", tag.getSlug());
        assertEquals("#fff000", tag.getColor());
        assertEquals("desc", tag.getDescription());
        assertEquals(3, tag.getUsageCount());
        assertFalse(tag.isDeleted());
        assertEquals("admin", tag.getCreatedBy());
        assertFalse(tag.isBuiltIn());

        TestIo.output("domainMapped", true);
    }

    @Test
    void toDataObject_shouldMapDomainToDataObject() {
        TagInfraAssembler assembler = new TagInfraAssembler();
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj("tag-1"), "Java", "java",
                "#fff000", "desc", Set.of());
        tag.setBuiltIn(false);
        tag.setUsageCount(3);

        TestIo.input("tagId", tag.getId().getValue());
        TestIo.input("tagName", tag.getName());

        TagInfraDataObj dataObject = assembler.toDataObject(tag);

        assertEquals("tag-1", dataObject.getId());
        assertEquals("Java", dataObject.getName());
        assertEquals("java", dataObject.getSlug());
        assertEquals("#fff000", dataObject.getColor());
        assertEquals("desc", dataObject.getDescription());
        assertFalse(Boolean.TRUE.equals(dataObject.getBuiltIn()));
        assertEquals(3, dataObject.getUsageCount());

        TestIo.output("dataObjectMapped", true);
    }

    @Test
    void toDomain_shouldSetDeletedTrueWhenDataObjectDeletedIsTrue() {
        TagInfraAssembler assembler = new TagInfraAssembler();
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId("tag-1");
        dataObject.setName("Java");
        dataObject.setDeleted(true);
        dataObject.setCreatedBy("admin");
        dataObject.setUpdatedBy("admin");

        TestIo.input("tagId", dataObject.getId());
        TestIo.input("deleted", dataObject.getDeleted());

        TagDomainAggregate tag = assembler.toDomain(dataObject, Set.of(), Set.of(), 0);

        assertTrue(tag.isDeleted());

        TestIo.output("deletedTrue", true);
    }

    @Test
    void toCategoryIdValues_shouldConvertToStringSet() {
        TagInfraAssembler assembler = new TagInfraAssembler();
        Set<TagCategoryIdDomainValueObj> categoryIds = Set.of(
                new TagCategoryIdDomainValueObj("cat-1"),
                new TagCategoryIdDomainValueObj("cat-2"));

        TestIo.input("categoryIdsSize", categoryIds.size());

        Set<String> values = assembler.toCategoryIdValues(categoryIds);

        assertEquals(Set.of("cat-1", "cat-2"), values);

        TestIo.output("valuesConverted", true);
    }
}
