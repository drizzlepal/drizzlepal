package com.drizzlepal.domains.schedule.infrastructure.api;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.infrastructure.persistence.mapper.ScheduleTagInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** ScheduleTagReferenceInfraApi 单元测试。 */
class ScheduleTagReferenceInfraApiTest {

    @Test
    void countTagReferences_shouldDelegateToMapper() {
        ScheduleTagInfraMapper mapper = mock(ScheduleTagInfraMapper.class);
        when(mapper.countByTagId(anyString())).thenReturn(Long.valueOf(5L));

        ScheduleTagReferenceInfraApi api = new ScheduleTagReferenceInfraApi(mapper);

        TestIo.input("tagId", "tag-1");
        long result = api.countTagReferences("tag-1");
        TestIo.output("count", result);
        assertEquals(5L, result);
    }

    @Test
    void remapTagReferences_shouldDelegateToMapper() {
        ScheduleTagInfraMapper mapper = mock(ScheduleTagInfraMapper.class);
        when(mapper.remapTagId(anyString(), anyString())).thenReturn(Integer.valueOf(3));

        ScheduleTagReferenceInfraApi api = new ScheduleTagReferenceInfraApi(mapper);

        TestIo.input("fromTagId", "tag-1");
        TestIo.input("toTagId", "tag-2");
        long result = api.remapTagReferences("tag-1", "tag-2");
        TestIo.output("count", result);
        assertEquals(3L, result);
    }

}
