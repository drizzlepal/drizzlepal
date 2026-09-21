package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.aggregate.Resource;
import com.drizzlepal.domains.auth.domain.model.enums.ResourceType;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceId;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.ResourceDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.ResourceMapper;

class ResourceRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    private static final String TEST_RESOURCE_ID = "test.resource.tag.001";

    @Autowired
    private ResourceRepositoryImpl resourceRepository;

    @Autowired
    private ResourceMapper resourceMapper;

    @BeforeEach
    void setUp() {
        resourceMapper.deleteById(TEST_RESOURCE_ID);
    }

    @Test
    void updateClearingTagPersistsNull() {
        ResourceDO empty = resourceMapper.selectById(TEST_RESOURCE_ID);
        TestIo.input("tagId", "null");
        TestIo.output("created", empty == null);
        assertNull(empty);

        resourceRepository.save(new Resource(new ResourceId(TEST_RESOURCE_ID), ResourceType.API, "测试资源A"));
        Resource withTag = new Resource(new ResourceId(TEST_RESOURCE_ID), ResourceType.API, "测试资源A");
        withTag.setTagId("test.tag.001");
        resourceRepository.save(withTag);

        TestIo.output("tagIdAfterSet", resourceMapper.selectById(TEST_RESOURCE_ID).getTagId());
        assertEquals("test.tag.001", resourceMapper.selectById(TEST_RESOURCE_ID).getTagId());

        Resource cleared = new Resource(new ResourceId(TEST_RESOURCE_ID), ResourceType.API, "测试资源A");
        cleared.setTagId(null);
        resourceRepository.save(cleared);

        TestIo.output("tagIdAfterClear", resourceMapper.selectById(TEST_RESOURCE_ID).getTagId());
        assertNull(resourceMapper.selectById(TEST_RESOURCE_ID).getTagId());
    }

    @Test
    void updatePreservesBuiltIn() {
        Resource created = new Resource(new ResourceId(TEST_RESOURCE_ID), ResourceType.API, "测试资源A");
        created.setBuiltIn(true);
        resourceRepository.save(created);

        Resource updated = new Resource(new ResourceId(TEST_RESOURCE_ID), ResourceType.API, "测试资源B");
        updated.setBuiltIn(false);
        resourceRepository.save(updated);

        ResourceDO row = resourceMapper.selectById(TEST_RESOURCE_ID);
        TestIo.input("name", "测试资源B");
        TestIo.output("builtIn", row.getBuiltIn());
        assertTrue(Boolean.TRUE.equals(row.getBuiltIn()));
    }

}