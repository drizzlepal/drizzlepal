package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.aggregate.ResourceDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceInfraMapper;

class ResourceRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String TEST_RESOURCE_ID = "test.resource.tag.001";

    @Autowired
    private ResourceInfraRepository resourceRepository;

    @Autowired
    private ResourceInfraMapper resourceMapper;

    @BeforeEach
    void setUp() {
        resourceMapper.deleteById(TEST_RESOURCE_ID);
    }

    @Test
    void updateClearingTagPersistsNull() {
        ResourceInfraDataObj empty = resourceMapper.selectById(TEST_RESOURCE_ID);
        TestIo.input("tagId", "null");
        TestIo.output("created", empty == null);
        assertNull(empty);

        resourceRepository.save(new ResourceDomainAggregate(new ResourceIdDomainValueObj(TEST_RESOURCE_ID),
                ResourceTypeDomainEnum.API, "测试资源A"));
        ResourceDomainAggregate withTag = new ResourceDomainAggregate(new ResourceIdDomainValueObj(TEST_RESOURCE_ID),
                ResourceTypeDomainEnum.API, "测试资源A");
        withTag.setTagId("test.tag.001");
        resourceRepository.save(withTag);

        TestIo.output("tagIdAfterSet", resourceMapper.selectById(TEST_RESOURCE_ID).getTagId());
        assertEquals("test.tag.001", resourceMapper.selectById(TEST_RESOURCE_ID).getTagId());

        ResourceDomainAggregate cleared = new ResourceDomainAggregate(new ResourceIdDomainValueObj(TEST_RESOURCE_ID),
                ResourceTypeDomainEnum.API, "测试资源A");
        cleared.setTagId(null);
        resourceRepository.save(cleared);

        TestIo.output("tagIdAfterClear", resourceMapper.selectById(TEST_RESOURCE_ID).getTagId());
        assertNull(resourceMapper.selectById(TEST_RESOURCE_ID).getTagId());
    }

    @Test
    void updatePreservesBuiltIn() {
        ResourceDomainAggregate created = new ResourceDomainAggregate(new ResourceIdDomainValueObj(TEST_RESOURCE_ID),
                ResourceTypeDomainEnum.API, "测试资源A");
        created.setBuiltIn(true);
        resourceRepository.save(created);

        ResourceDomainAggregate updated = new ResourceDomainAggregate(new ResourceIdDomainValueObj(TEST_RESOURCE_ID),
                ResourceTypeDomainEnum.API, "测试资源B");
        updated.setBuiltIn(false);
        resourceRepository.save(updated);

        ResourceInfraDataObj row = resourceMapper.selectById(TEST_RESOURCE_ID);
        TestIo.input("name", "测试资源B");
        TestIo.output("builtIn", row.getBuiltIn());
        assertTrue(Boolean.TRUE.equals(row.getBuiltIn()));
    }

}