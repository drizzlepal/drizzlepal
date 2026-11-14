package com.drizzlepal.domains.tool.infrastructure.assembler;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;
import com.drizzlepal.domains.tool.infrastructure.persistence.dataobject.ToolInfraDataObj;

/** 工具装配器 DO<->领域聚合 转换测试。 */
class ToolInfraAssemblerTest {

    @Test
    void toDomain_nullDataObject_returnsNull() {
        ToolInfraAssembler assembler = new ToolInfraAssembler();

        TestIo.input("dataObject", "null");
        ToolDomainAggregate result = assembler.toDomain(null);
        TestIo.output("resultNull", result == null);
        Assertions.assertNull(result);
    }

    @Test
    void toDomain_and_toDataObject_roundtrip() {
        ToolInfraAssembler assembler = new ToolInfraAssembler();
        LocalDateTime now = LocalDateTime.of(2026, 11, 13, 10, 30);

        ToolInfraDataObj dataObject = new ToolInfraDataObj();
        dataObject.setId("tool-1");
        dataObject.setCode("id-photo");
        dataObject.setName("证件照");
        dataObject.setDescription("标准证件照");
        dataObject.setCategory("IMAGE");
        dataObject.setIcon("icon.svg");
        dataObject.setEnabled(true);
        dataObject.setSortOrder(3);
        dataObject.setBuiltIn(false);
        dataObject.setCreatedBy("user-1");
        dataObject.setUpdatedBy("user-2");
        dataObject.setDeleted(false);
        dataObject.setDeletedBy(null);
        dataObject.setCreatedAt(now);
        dataObject.setUpdatedAt(now);
        dataObject.setDeletedAt(null);

        TestIo.input("id", "tool-1");
        ToolDomainAggregate domain = assembler.toDomain(dataObject);
        TestIo.output("domainId", domain.getId().getValue());
        Assertions.assertNotNull(domain);
        Assertions.assertEquals("tool-1", domain.getId().getValue());
        Assertions.assertEquals("id-photo", domain.getCode());
        Assertions.assertEquals("证件照", domain.getName());
        Assertions.assertEquals(true, domain.isEnabled());
        Assertions.assertEquals(3, domain.getSortOrder());
        Assertions.assertEquals(false, domain.isBuiltIn());

        TestIo.input("tagIds", "[tag-1]");
        ToolDomainAggregate withTags = assembler.toDomain(dataObject, List.of("tag-1"));
        TestIo.output("tagSize", withTags.getTagIds().size());
        Assertions.assertEquals(1, withTags.getTagIds().size());
        Assertions.assertEquals("tag-1", withTags.getTagIds().get(0));

        TestIo.input("call", "toDataObject");
        ToolInfraDataObj back = assembler.toDataObject(domain);
        TestIo.output("backCode", back.getCode());
        TestIo.output("backEnabled", back.getEnabled());
        Assertions.assertEquals("tool-1", back.getId());
        Assertions.assertEquals("id-photo", back.getCode());
        Assertions.assertEquals("证件照", back.getName());
        Assertions.assertEquals(true, back.getEnabled());
        Assertions.assertEquals(Integer.valueOf(3), back.getSortOrder());
    }
}
