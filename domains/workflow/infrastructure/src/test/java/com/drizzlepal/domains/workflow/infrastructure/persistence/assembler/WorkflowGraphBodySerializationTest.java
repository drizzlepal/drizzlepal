package com.drizzlepal.domains.workflow.infrastructure.persistence.assembler;

import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.WorkflowNodeSpec;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * LOOP 节点嵌套循环体（body）在 JSON 落库路径上的序列化往返测试。
 *
 * <p>
 * 覆盖定义侧 {@link WorkflowAssembler} 与实例侧 {@link WorkflowInstanceAssembler}， 确保
 * body 子图不会在保存/加载过程中丢失。
 * </p>
 */
class WorkflowGraphBodySerializationTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
    }

    private WorkflowNodeSpec agent(String key) {
        return new WorkflowNodeSpec(key, key, WorkflowNodeType.AGENT, Map.of("prompt", "p-" + key), 10, 20);
    }

    private WorkflowNodeSpec loop(String key, int maxIterations, WorkflowGraph body) {
        return new WorkflowNodeSpec(key, key, Map.of("maxIterations", maxIterations, "loopType", "FOR_EACH"), body);
    }

    /** 两层嵌套：loop1 -> body[a0, loop2 -> body[a1, a2]]。 */
    private WorkflowGraph nestedGraph() {
        WorkflowGraph innerBody = new WorkflowGraph(List.of(agent("a1"), agent("a2")),
                List.of(new WorkflowEdgeSpec("a1", "a2", null)));
        WorkflowNodeSpec innerLoop = loop("loop2", 4, innerBody);
        WorkflowGraph outerBody = new WorkflowGraph(List.of(agent("a0"), innerLoop),
                List.of(new WorkflowEdgeSpec("a0", "loop2", null)));
        return new WorkflowGraph(List.of(loop("loop1", 3, outerBody)), List.of());
    }

    @Test
    void shouldRoundTripNestedBodyThroughDefinitionAssembler() {
        WorkflowAssembler assembler = new WorkflowAssembler(objectMapper);
        WorkflowGraph graph = nestedGraph();

        String json = assembler.toJson(graph);
        WorkflowGraph restored = assembler.fromJson(json);

        WorkflowNodeSpec loop1 = restored.getNodes().get(0);
        WorkflowNodeSpec loop2 = loop1.getBody().getNodes().get(1);

        TestIo.input("loop1MaxIterations", 3);
        TestIo.input("loop2MaxIterations", 4);
        TestIo.output("restoredNestingDepth", restored.maxNestingDepth());
        TestIo.output("innerBodyNodes", loop2.getBody().getNodes().size());

        assertEquals(WorkflowNodeType.LOOP, loop1.getType());
        assertEquals("3", String.valueOf(loop1.getConfig().get("maxIterations")));
        assertEquals(2, restored.maxNestingDepth());
        assertEquals(WorkflowNodeType.LOOP, loop2.getType());
        assertEquals("FOR_EACH", loop2.getConfig().get("loopType"));
        assertEquals(2, loop2.getBody().getNodes().size());
        assertEquals("a2", loop2.getBody().getNodes().get(1).getKey());
        assertEquals("p-a2", loop2.getBody().getNodes().get(1).getConfig().get("prompt"));
    }

    @Test
    void shouldRoundTripNestedBodyThroughInstanceAssembler() {
        WorkflowGraph graph = nestedGraph();
        WorkflowInstance instance = WorkflowInstance.create("def-1", "code", "name", WorkflowTriggerSource.MANUAL,
                "admin", graph);

        String graphJson = WorkflowInstanceAssembler.toDO(instance).getGraphJson();
        WorkflowInstance restored = WorkflowInstanceAssembler.toDomain(WorkflowInstanceAssembler.toDO(instance));

        WorkflowNodeSpec loop1 = restored.getGraph().getNodes().get(0);

        TestIo.input("instanceId", instance.getId());
        TestIo.output("graphJsonLength", graphJson.length());
        TestIo.output("restoredNestingDepth", restored.getGraph().maxNestingDepth());

        assertNotNull(graphJson);
        assertEquals(2, restored.getGraph().maxNestingDepth());
        assertEquals(WorkflowNodeType.LOOP, loop1.getType());
        assertNotNull(loop1.getBody());
        assertEquals(2, loop1.getBody().getNodes().size());
    }
}
