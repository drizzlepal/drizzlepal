package com.drizzlepal.domains.schedule.infrastructure.dubbo.mock;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.api.command.GetTagByIdRpcApiCommand;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagCategoryTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TagRpcApiMock 单元测试。 */
class TagRpcApiMockTest {

    @Test
    void getTagById_shouldReturnNull() {
        TagRpcApiMock mock = new TagRpcApiMock();
        TestIo.input("command", new GetTagByIdRpcApiCommand("tag-1"));
        TagDetailRpcApiResult result = mock.getTagById(new GetTagByIdRpcApiCommand("tag-1"));
        TestIo.output("result", result);
        assertNull(result);
    }

    @Test
    void getTagsByIds_shouldReturnEmptyList() {
        TagRpcApiMock mock = new TagRpcApiMock();
        TestIo.input("ids", List.of("tag-1", "tag-2"));
        List<TagDetailRpcApiResult> result = mock.getTagsByIds(List.of("tag-1", "tag-2"));
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void getTagMetadataByIds_shouldReturnEmptyList() {
        TagRpcApiMock mock = new TagRpcApiMock();
        TestIo.input("ids", List.of("tag-1"));
        List<TagDetailRpcApiResult> result = mock.getTagMetadataByIds(List.of("tag-1"));
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTree_shouldReturnEmptyList() {
        TagRpcApiMock mock = new TagRpcApiMock();
        TestIo.input("method", "getTagCategoryTree");
        List<TagCategoryTreeNodeRpcApiResult> result = mock.getTagCategoryTree();
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTagTree_noArgs_shouldReturnEmptyList() {
        TagRpcApiMock mock = new TagRpcApiMock();
        TestIo.input("method", "getTagCategoryTagTree");
        List<TagCategoryTagTreeNodeRpcApiResult> result = mock.getTagCategoryTagTree();
        TestIo.output("resultSize", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTagTree_withCommand_shouldReturnEmptyList() {
        TagRpcApiMock mock = new TagRpcApiMock();
        GetTagCategoryTagTreeRpcApiCommand command = new GetTagCategoryTagTreeRpcApiCommand(List.of("cat-1"));
        TestIo.input("command", command);
        List<TagCategoryTagTreeNodeRpcApiResult> result = mock.getTagCategoryTagTree(command);
        TestIo.output("resultSize", result.size());
        assertEquals(0, result.size());
    }

}
