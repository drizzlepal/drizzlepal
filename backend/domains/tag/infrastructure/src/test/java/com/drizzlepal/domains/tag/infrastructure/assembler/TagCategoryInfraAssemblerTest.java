package com.drizzlepal.domains.tag.infrastructure.assembler;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryInfraDataObj;

import static org.junit.jupiter.api.Assertions.*;

class TagCategoryInfraAssemblerTest {

    @Test
    void toDomain_shouldReturnNullWhenDataObjectIsNull() {
        TagCategoryInfraAssembler assembler = new TagCategoryInfraAssembler();

        TestIo.input("dataObject", null);

        assertNull(assembler.toDomain(null));

        TestIo.output("nullResult", true);
    }

    @Test
    void toDomain_shouldMapDataObjectToDomainAggregate() {
        TagCategoryInfraAssembler assembler = new TagCategoryInfraAssembler();
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId("cat-1");
        dataObject.setName("Backend");
        dataObject.setParentId(null);
        dataObject.setSort(1);
        dataObject.setDescription("desc");
        dataObject.setBuiltIn(false);
        dataObject.setDeleted(false);
        dataObject.setCreatedBy("admin");
        dataObject.setUpdatedBy("admin");
        dataObject.setCreatedAt(LocalDateTime.of(2026, 8, 12, 10, 0));
        dataObject.setUpdatedAt(LocalDateTime.of(2026, 8, 12, 11, 0));

        TestIo.input("categoryId", dataObject.getId());
        TestIo.input("categoryName", dataObject.getName());

        TagCategoryDomainAggregate category = assembler.toDomain(dataObject);

        assertEquals("cat-1", category.getId().getValue());
        assertEquals("Backend", category.getName());
        assertNull(category.getParentId());
        assertEquals(1, category.getSort());
        assertEquals("desc", category.getDescription());
        assertFalse(category.isBuiltIn());
        assertFalse(category.isDeleted());
        assertEquals("admin", category.getCreatedBy());

        TestIo.output("domainMapped", true);
    }

    @Test
    void toDomain_shouldMapParentIdWhenNotNull() {
        TagCategoryInfraAssembler assembler = new TagCategoryInfraAssembler();
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId("cat-2");
        dataObject.setName("Java");
        dataObject.setParentId("cat-1");
        dataObject.setSort(2);
        dataObject.setDescription(null);
        dataObject.setBuiltIn(true);
        dataObject.setDeleted(false);
        dataObject.setCreatedBy("admin");
        dataObject.setUpdatedBy("admin");

        TestIo.input("categoryId", dataObject.getId());
        TestIo.input("parentId", dataObject.getParentId());

        TagCategoryDomainAggregate category = assembler.toDomain(dataObject);

        assertEquals("cat-2", category.getId().getValue());
        assertNotNull(category.getParentId());
        assertEquals("cat-1", category.getParentId().getValue());
        assertTrue(category.isBuiltIn());

        TestIo.output("parentIdMapped", true);
    }

    @Test
    void toDataObject_shouldMapDomainToDataObjectWithNullParentId() {
        TagCategoryInfraAssembler assembler = new TagCategoryInfraAssembler();
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj("cat-1"), "Backend", null, 1, "desc");

        TestIo.input("categoryId", category.getId().getValue());
        TestIo.input("categoryName", category.getName());

        TagCategoryInfraDataObj dataObject = assembler.toDataObject(category);

        assertEquals("cat-1", dataObject.getId());
        assertEquals("Backend", dataObject.getName());
        assertNull(dataObject.getParentId());
        assertEquals(1, dataObject.getSort());
        assertEquals("desc", dataObject.getDescription());

        TestIo.output("dataObjectMapped", true);
    }

    @Test
    void toDataObject_shouldMapDomainToDataObjectWithParentId() {
        TagCategoryInfraAssembler assembler = new TagCategoryInfraAssembler();
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj("cat-2"), "Java",
                new TagCategoryIdDomainValueObj("cat-1"), 2, null);

        TestIo.input("categoryId", category.getId().getValue());
        TestIo.input("parentId", category.getParentId().getValue());

        TagCategoryInfraDataObj dataObject = assembler.toDataObject(category);

        assertEquals("cat-2", dataObject.getId());
        assertNotNull(dataObject.getParentId());
        assertEquals("cat-1", dataObject.getParentId());
        assertEquals(2, dataObject.getSort());

        TestIo.output("parentIdMapped", true);
    }
}
