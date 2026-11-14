package com.drizzlepal.domains.tag.infrastructure.port;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.api.AuthTagReferenceRpcApi;
import com.drizzlepal.domains.auth.api.result.AuthTagReferenceCountRpcApiResult;
import com.drizzlepal.domains.content.api.ContentTagReferenceRpcApi;
import com.drizzlepal.domains.schedule.api.ScheduleTagReferenceRpcApi;
import com.drizzlepal.domains.tool.api.ToolTagReferenceRpcApi;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TagReferenceInfraPortTest {

    @Test
    void count_shouldSumAllNonNullApis() {
        AuthTagReferenceRpcApi authApi = mock(AuthTagReferenceRpcApi.class);
        ContentTagReferenceRpcApi contentApi = mock(ContentTagReferenceRpcApi.class);
        ScheduleTagReferenceRpcApi scheduleApi = mock(ScheduleTagReferenceRpcApi.class);
        ToolTagReferenceRpcApi toolApi = mock(ToolTagReferenceRpcApi.class);

        when(authApi.countTagReferences("tag-1")).thenReturn(new AuthTagReferenceCountRpcApiResult(3, 2, 1));
        when(contentApi.countTagReferences("tag-1")).thenReturn(4L);
        when(scheduleApi.countTagReferences("tag-1")).thenReturn(5L);
        when(toolApi.countTagReferences("tag-1")).thenReturn(6L);

        TagReferenceInfraPort port = new TagReferenceInfraPort(authApi, contentApi, scheduleApi, toolApi);

        TestIo.input("tagId", "tag-1");
        long count = port.count("tag-1");

        assertEquals(3 + 2 + 1 + 4 + 5 + 6, count);
        TestIo.output("count", count);
    }

    @Test
    void count_shouldSkipNullApis() {
        AuthTagReferenceRpcApi authApi = mock(AuthTagReferenceRpcApi.class);
        when(authApi.countTagReferences("tag-1")).thenReturn(new AuthTagReferenceCountRpcApiResult(1, 0, 0));

        TagReferenceInfraPort port = new TagReferenceInfraPort(authApi, null, null, null);

        TestIo.input("tagId", "tag-1");
        long count = port.count("tag-1");

        assertEquals(1L, count);
        TestIo.output("count", count);
    }

    @Test
    void remap_shouldSumAllNonNullApis() {
        AuthTagReferenceRpcApi authApi = mock(AuthTagReferenceRpcApi.class);
        ContentTagReferenceRpcApi contentApi = mock(ContentTagReferenceRpcApi.class);
        ScheduleTagReferenceRpcApi scheduleApi = mock(ScheduleTagReferenceRpcApi.class);
        ToolTagReferenceRpcApi toolApi = mock(ToolTagReferenceRpcApi.class);

        when(authApi.remapTagReferences("from", "to")).thenReturn(2L);
        when(contentApi.remapTagReferences("from", "to")).thenReturn(3L);
        when(scheduleApi.remapTagReferences("from", "to")).thenReturn(4L);
        when(toolApi.remapTagReferences("from", "to")).thenReturn(5L);

        TagReferenceInfraPort port = new TagReferenceInfraPort(authApi, contentApi, scheduleApi, toolApi);

        TestIo.input("fromTagId", "from");
        TestIo.input("toTagId", "to");
        long remapped = port.remap("from", "to");

        assertEquals(2 + 3 + 4 + 5, remapped);
        TestIo.output("remapped", remapped);
    }

    @Test
    void remap_shouldSkipNullApis() {
        ScheduleTagReferenceRpcApi scheduleApi = mock(ScheduleTagReferenceRpcApi.class);
        when(scheduleApi.remapTagReferences("from", "to")).thenReturn(7L);

        TagReferenceInfraPort port = new TagReferenceInfraPort(null, null, scheduleApi, null);

        TestIo.input("fromTagId", "from");
        TestIo.input("toTagId", "to");
        long remapped = port.remap("from", "to");

        assertEquals(7L, remapped);
        TestIo.output("remapped", remapped);
    }

    @Test
    void countAndRemap_shouldReturnZeroWhenAllApisNull() {
        TagReferenceInfraPort port = new TagReferenceInfraPort(null, null, null, null);

        TestIo.input("tagId", "tag-1");
        TestIo.input("fromTagId", "from");
        TestIo.input("toTagId", "to");

        assertEquals(0L, port.count("tag-1"));
        assertEquals(0L, port.remap("from", "to"));

        TestIo.output("countZero", true);
        TestIo.output("remapZero", true);
    }
}
