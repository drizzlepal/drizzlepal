package com.drizzlepal.domains.auth.infrastructure.dubbo.mock;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.api.command.GetTagByIdRpcApiCommand;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult;

/**
 * {@link TagRpcApiMock} 单元测试（Mockito，不依赖 tag 服务）：tag 服务不可用时的降级 Mock 返回空数据。
 */
class TagRpcApiMockTest {

    private final TagRpcApiMock mock = new TagRpcApiMock();

    @Test
    void getTagById_returnsNull() {
        GetTagByIdRpcApiCommand command = mock(GetTagByIdRpcApiCommand.class);
        when(command.getId()).thenReturn("tag-1");

        TestIo.input("tagId", "tag-1");
        TagDetailRpcApiResult result = mock.getTagById(command);

        TestIo.output("resultNull", result == null);
        assertNull(result);
    }

    @Test
    void getTagsByIds_returnsEmptyList() {
        TestIo.input("idCount", 2);
        List<TagDetailRpcApiResult> result = mock.getTagsByIds(List.of("tag-1", "tag-2"));

        TestIo.output("resultEmpty", result.isEmpty());
        assertTrue(result.isEmpty());
    }

    @Test
    void getTagMetadataByIds_returnsEmptyList() {
        TestIo.input("idCount", 1);
        List<TagDetailRpcApiResult> result = mock.getTagMetadataByIds(List.of("tag-1"));

        TestIo.output("resultEmpty", result.isEmpty());
        assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTree_returnsEmptyList() {
        TestIo.input("invoked", true);
        List<?> result = mock.getTagCategoryTree();

        TestIo.output("resultEmpty", result.isEmpty());
        assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTagTree_returnsEmptyList() {
        TestIo.input("invoked", true);
        List<?> result = mock.getTagCategoryTagTree();

        TestIo.output("resultEmpty", result.isEmpty());
        assertTrue(result.isEmpty());
    }

    @Test
    void getTagCategoryTagTreeWithCommand_returnsEmptyList() {
        GetTagCategoryTagTreeRpcApiCommand command = new GetTagCategoryTagTreeRpcApiCommand(List.of("cat-1"));

        TestIo.input("categoryCount", 1);
        List<?> result = mock.getTagCategoryTagTree(command);

        TestIo.output("resultEmpty", result.isEmpty());
        assertTrue(result.isEmpty());
    }
}
