package com.drizzlepal.domains.common.domain.structure;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.application.service.TreeBuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TreeBuilderTest {

    @Test
    void buildsNestedTreeFromFlatList() {
        List<Node> all = List.of(new Node("root", null), new Node("child", "root"), new Node("leaf", "child"));

        List<TreeNode> tree = TreeBuilder.build(all, null, Node::parentId, Node::id,
                (node, children) -> new TreeNode(node.id(), children));

        TestIo.output("rootCount", tree.size());
        TestIo.output("childCount", tree.get(0).children().size());
        assertEquals(1, tree.size());
        assertEquals("leaf", tree.get(0).children().get(0).children().get(0).id());
    }

    private record Node(String id, String parentId) {}

    private record TreeNode(String id, List<TreeNode> children) {}

}
