package com.drizzlepal.domains.tool.infrastructure.port;

import java.lang.reflect.Field;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.api.TagRpcApi;
import com.drizzlepal.domains.tag.api.command.GetTagByIdRpcApiCommand;
import com.drizzlepal.domains.tag.api.command.GetTagCategoryTagTreeRpcApiCommand;
import com.drizzlepal.domains.tag.api.result.TagCategoryTagTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagCategoryTreeNodeRpcApiResult;
import com.drizzlepal.domains.tag.api.result.TagDetailRpcApiResult;

/** 工具标签查询端口测试（Mock tag RPC，反射注入）。 */
class ToolTagQueryInfraPortTest {

    private ToolTagQueryInfraPort newPort(List<TagDetailRpcApiResult> tagsByIds,
            List<TagCategoryTagTreeNodeRpcApiResult> tagTree) throws Exception {
        ToolTagQueryInfraPort port = new ToolTagQueryInfraPort();
        TagRpcApi tagApi = Mockito.mock(TagRpcApi.class);
        Mockito.when(tagApi.getTagsByIds(List.of("tag-1"))).thenReturn(tagsByIds);
        Mockito.when(tagApi.getTagCategoryTagTree(
                Mockito.any(GetTagCategoryTagTreeRpcApiCommand.class))).thenReturn(tagTree);
        Field field = ToolTagQueryInfraPort.class.getDeclaredField("tagApiService");
        field.setAccessible(true);
        field.set(port, tagApi);
        return port;
    }

    @Test
    void findByIds_nullOrEmpty() {
        ToolTagQueryInfraPort port = new ToolTagQueryInfraPort();

        TestIo.input("tagIds", "null");
        Assertions.assertTrue(port.findByIds(null).isEmpty());
        TestIo.output("empty", true);

        TestIo.input("tagIds", "empty");
        Assertions.assertTrue(port.findByIds(List.of()).isEmpty());
        TestIo.output("empty2", true);
    }

    @Test
    void findByIds_mapped() throws Exception {
        TagDetailRpcApiResult tag = Mockito.mock(TagDetailRpcApiResult.class);
        Mockito.when(tag.getId()).thenReturn("tag-1");
        Mockito.when(tag.getName()).thenReturn("标签1");
        Mockito.when(tag.getCategoryIds()).thenReturn(List.of("cat-1"));
        Mockito.when(tag.getColor()).thenReturn("#ff0000");
        Mockito.when(tag.getDescription()).thenReturn("描述");

        ToolTagQueryInfraPort port = newPort(List.of(tag), List.of());

        TestIo.input("tagIds", "[tag-1]");
        List<com.drizzlepal.domains.tool.domain.model.valueobject.TagInfoDomainValueObj> result =
                port.findByIds(List.of("tag-1"));
        TestIo.output("size", result.size());
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("tag-1", result.get(0).getId());
        Assertions.assertEquals("标签1", result.get(0).getName());
    }

    @Test
    void findTagTree_mapped() throws Exception {
        TagCategoryTagTreeNodeRpcApiResult node = Mockito.mock(TagCategoryTagTreeNodeRpcApiResult.class);
        Mockito.when(node.getId()).thenReturn("cat-tool");
        Mockito.when(node.getName()).thenReturn("工具类");
        Mockito.when(node.getParentId()).thenReturn(null);
        Mockito.when(node.getSort()).thenReturn(1);
        Mockito.when(node.getDescription()).thenReturn("工具类别");
        Mockito.when(node.getChildren()).thenReturn(List.of());
        Mockito.when(node.getTags()).thenReturn(List.of());

        ToolTagQueryInfraPort port = newPort(List.of(), List.of(node));

        TestIo.input("call", "findTagTree");
        List<com.drizzlepal.domains.tool.domain.model.valueobject.TagCategoryNodeDomainValueObj> result =
                port.findTagTree();
        TestIo.output("size", result.size());
        Assertions.assertEquals(1, result.size());
        Assertions.assertEquals("cat-tool", result.get(0).getId());
        Assertions.assertEquals("工具类", result.get(0).getName());
    }
}
