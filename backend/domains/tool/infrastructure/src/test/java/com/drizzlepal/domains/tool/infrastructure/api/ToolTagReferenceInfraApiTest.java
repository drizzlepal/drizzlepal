package com.drizzlepal.domains.tool.infrastructure.api;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolTagInfraMapper;

/** 工具标签引用门面测试（Mock mapper）。 */
class ToolTagReferenceInfraApiTest {

    @Test
    void countTagReferences_and_remapTagReferences() {
        ToolTagInfraMapper mapper = Mockito.mock(ToolTagInfraMapper.class);
        Mockito.when(mapper.countByTagId("tag-1")).thenReturn(7L);
        Mockito.when(mapper.remapTagId("fromTag", "toTag")).thenReturn(3);

        ToolTagReferenceInfraApi api = new ToolTagReferenceInfraApi(mapper);

        TestIo.input("tagId", "tag-1");
        long count = api.countTagReferences("tag-1");
        TestIo.output("count", count);
        Assertions.assertEquals(7L, count);

        TestIo.input("fromTagId", "fromTag");
        TestIo.input("toTagId", "toTag");
        long remapped = api.remapTagReferences("fromTag", "toTag");
        TestIo.output("remapped", remapped);
        Assertions.assertEquals(3L, remapped);
    }
}
