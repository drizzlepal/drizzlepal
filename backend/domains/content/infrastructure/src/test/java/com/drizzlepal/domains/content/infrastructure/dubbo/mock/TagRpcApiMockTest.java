package com.drizzlepal.domains.content.infrastructure.dubbo.mock;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.api.command.GetTagByIdRpcApiCommand;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagCategoryTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult;

/**
 * {@link TagRpcApiMock} 单元测试：tag 域不可用时的降级返回值。
 */
class TagRpcApiMockTest {

    private final TagRpcApiMock mockApi = new TagRpcApiMock();

    @Test
    void getTagById_shouldReturnNull() {
        TestIo.input("tagId", "tag-1");

        TagDetailRpcApiResult result = mockApi.getTagById(new GetTagByIdRpcApiCommand("tag-1"));

        TestIo.output("result", "null");
        Assertions.assertNull(result);
    }

    @Test
    void getTagsByIds_shouldReturnEmptyList() {
        TestIo.input("tagIds", List.of("tag-1", "tag-2"));

        List<TagDetailRpcApiResult> result = mockApi.getTagsByIds(List.of("tag-1", "tag-2"));

        TestIo.output("resultSize", result.size());
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getTagMetadataByIds_shouldReturnEmptyList() {
        TestIo.input("tagIds", List.of("tag-1"));

        List<TagDetailRpcApiResult> result = mockApi.getTagMetadataByIds(List.of("tag-1"));

        TestIo.output("resultSize", result.size());
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTree_shouldReturnEmptyList() {
        TestIo.input("invoked", true);

        List<TagCategoryTreeNodeRpcApiResult> result = mockApi.getTagCategoryTree();

        TestIo.output("resultSize", result.size());
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTagTree_shouldReturnEmptyList() {
        TestIo.input("invoked", true);

        List<TagCategoryTagTreeNodeRpcApiResult> result = mockApi.getTagCategoryTagTree();

        TestIo.output("resultSize", result.size());
        Assertions.assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTagTree_withCommand_shouldReturnEmptyList() {
        TestIo.input("categoryIds", List.of("category-1"));

        List<TagCategoryTagTreeNodeRpcApiResult> result = mockApi
                .getTagCategoryTagTree(new GetTagCategoryTagTreeRpcApiCommand(List.of("category-1")));

        TestIo.output("resultSize", result.size());
        Assertions.assertTrue(result.isEmpty());
    }
}
