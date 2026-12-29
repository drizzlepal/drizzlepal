package com.drizzlepal.domains.schedule.infrastructure.port;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagCategoryNodeDomainValueObj;
import com.drizzlepal.domains.schedule.domain.model.valueobject.TagInfoDomainValueObj;
import com.drizzlepal.domains.tag.api.TagRpcApi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** ScheduleTagQueryInfraPort 单元测试。 */
class ScheduleTagQueryInfraPortTest {

    @Test
    void findByIds_shouldReturnEmptyWhenNull() {
        ScheduleTagQueryInfraPort port = new ScheduleTagQueryInfraPort();
        ReflectionTestUtils.setField(port, "tagApiService", mock(TagRpcApi.class));

        TestIo.input("tagIds", null);
        List<TagInfoDomainValueObj> result = port.findByIds(null);
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void findByIds_shouldReturnEmptyWhenEmpty() {
        ScheduleTagQueryInfraPort port = new ScheduleTagQueryInfraPort();
        ReflectionTestUtils.setField(port, "tagApiService", mock(TagRpcApi.class));

        TestIo.input("tagIds", List.of());
        List<TagInfoDomainValueObj> result = port.findByIds(List.of());
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void findByIds_shouldReturnMappedTags() {
        TagRpcApi tagApiService = mock(TagRpcApi.class);
        com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult detail =
                new com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult(
                        "tag-1", "工作", null, List.of("cat-1"), "#ff0000", null, List.of(), 0);
        when(tagApiService.getTagMetadataByIds(anyList())).thenReturn(List.of(detail));

        ScheduleTagQueryInfraPort port = new ScheduleTagQueryInfraPort();
        ReflectionTestUtils.setField(port, "tagApiService", tagApiService);

        TestIo.input("tagIds", List.of("tag-1"));
        List<TagInfoDomainValueObj> result = port.findByIds(List.of("tag-1"));
        TestIo.output("resultSize", result.size());
        assertEquals(1, result.size());
        assertEquals("tag-1", result.get(0).getId());
    }

    @Test
    void findTagTree_shouldReturnMappedTree() {
        TagRpcApi tagApiService = mock(TagRpcApi.class);
        com.drizzlepal.domains.tag.api.result.TagRpcApiResult tagResult =
                new com.drizzlepal.domains.tag.api.result.TagRpcApiResult(
                        "tag-1", "工作", null, List.of("cat-1"), "#ff0000", "工作类标签");
        com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult node =
                new com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult(
                        "cat-1", "类别", null, 1, "desc", List.of(), List.of(tagResult));
        when(tagApiService.getTagCategoryTagTree(any()))
                .thenReturn(List.of(node));

        ScheduleTagQueryInfraPort port = new ScheduleTagQueryInfraPort();
        ReflectionTestUtils.setField(port, "tagApiService", tagApiService);

        TestIo.input("method", "findTagTree");
        List<TagCategoryNodeDomainValueObj> result = port.findTagTree();
        TestIo.output("resultSize", result.size());
        assertEquals(1, result.size());
        assertEquals("cat-1", result.get(0).getId());
    }

}
