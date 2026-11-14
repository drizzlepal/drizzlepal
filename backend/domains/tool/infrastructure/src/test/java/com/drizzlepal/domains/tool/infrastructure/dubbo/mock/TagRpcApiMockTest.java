package com.drizzlepal.domains.tool.infrastructure.dubbo.mock;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.api.command.GetTagByIdRpcApiCommand;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagCategoryTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult;

/** TagRpcApiMock 降级行为测试。 */
class TagRpcApiMockTest {

    private final TagRpcApiMock mock = new TagRpcApiMock();

    @Test
    void allMethods_degradeGracefully() {
        GetTagByIdRpcApiCommand cmd = new GetTagByIdRpcApiCommand("tag-1");
        GetTagCategoryTagTreeRpcApiCommand treeCmd = new GetTagCategoryTagTreeRpcApiCommand(List.of("cat-tool"));

        TestIo.input("call", "getTagById");
        TagDetailRpcApiResult byId = mock.getTagById(cmd);
        TestIo.output("byIdNull", byId == null);
        Assertions.assertNull(byId);

        TestIo.input("call", "getTagsByIds");
        List<TagDetailRpcApiResult> byIds = mock.getTagsByIds(List.of("tag-1"));
        TestIo.output("byIdsEmpty", byIds.isEmpty());
        Assertions.assertTrue(byIds.isEmpty());

        TestIo.input("call", "getTagMetadataByIds");
        List<TagDetailRpcApiResult> meta = mock.getTagMetadataByIds(List.of("tag-1"));
        TestIo.output("metaEmpty", meta.isEmpty());
        Assertions.assertTrue(meta.isEmpty());

        TestIo.input("call", "getTagCategoryTree");
        List<TagCategoryTreeNodeRpcApiResult> tree = mock.getTagCategoryTree();
        TestIo.output("treeEmpty", tree.isEmpty());
        Assertions.assertTrue(tree.isEmpty());

        TestIo.input("call", "getTagCategoryTagTree_noArg");
        List<TagCategoryTagTreeNodeRpcApiResult> treeNoArg = mock.getTagCategoryTagTree();
        TestIo.output("treeNoArgEmpty", treeNoArg.isEmpty());
        Assertions.assertTrue(treeNoArg.isEmpty());

        TestIo.input("call", "getTagCategoryTagTree_withCmd");
        List<TagCategoryTagTreeNodeRpcApiResult> treeWithCmd = mock.getTagCategoryTagTree(treeCmd);
        TestIo.output("treeWithCmdEmpty", treeWithCmd.isEmpty());
        Assertions.assertTrue(treeWithCmd.isEmpty());
    }
}
