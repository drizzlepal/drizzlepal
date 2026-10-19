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
 * 环（回边 LoopControl）与节点编排信息在 JSON 落库路径上的序列化往返测试。
 *
 * <p>
 * 覆盖定义侧 {@link WorkflowAssembler} 与实例侧 {@link WorkflowInstanceAssembler}， 确保
 * 回边的 loopControl 终止参数与节点配置不会在保存/加载过程中丢失。
 * </p>
 */
class WorkflowGraphBodySerializationTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
    }

    private WorkflowNodeSpec task(String key) {
        return new WorkflowNodeSpec(key, key, WorkflowNodeType.STATIC_TASK, Map.of("command", "run-" + key));
    }

    /** 含一个环的图：A → B →（回边 loopControl）→ A，B 另有出口边 → C。 */
    private WorkflowGraph cyclicGraph() {
        WorkflowEdgeSpec.LoopControl loopControl = new WorkflowEdgeSpec.LoopControl(3, 60, 1, null);
        return new WorkflowGraph(List.of(task("A"), task("B"), task("C")),
                List.of(new WorkflowEdgeSpec("A", "B", null), new WorkflowEdgeSpec("B", "A", null, loopControl),
                        new WorkflowEdgeSpec("B", "C", "steps.B.output.status == 'executed'")));
    }

    @Test
    void shouldRoundTripCycleThroughDefinitionAssembler() {
        WorkflowAssembler assembler = new WorkflowAssembler(objectMapper);
        WorkflowGraph graph = cyclicGraph();

        String json = assembler.toJson(graph);
        WorkflowGraph restored = assembler.fromJson(json);

        TestIo.input("edgeCount", graph.getEdges().size());
        TestIo.output("restoredNodeCount", restored.getNodes().size());
        TestIo.output("restoredEdgeCount", restored.getEdges().size());

        assertEquals(3, restored.getNodes().size());
        assertEquals(3, restored.getEdges().size());
        WorkflowEdgeSpec backEdge = restored.getEdges().get(1);
        assertTrue(backEdge.isBackEdge());
        assertEquals(3, backEdge.getLoopControl().maxIterations());
        assertEquals(60, backEdge.getLoopControl().maxWallClockSeconds());
        assertEquals("A", backEdge.getTo());
        assertEquals(1, restored.maxNestingDepth());
        assertEquals("run-B", restored.getNodes().get(1).getConfig().get("command"));
        assertEquals("steps.B.output.status == 'executed'", restored.getEdges().get(2).getCondition());
    }

    @Test
    void shouldRoundTripCycleThroughInstanceAssembler() {
        WorkflowGraph graph = cyclicGraph();
        WorkflowInstance instance = WorkflowInstance.create("def-1", "code", "name", WorkflowTriggerSource.MANUAL,
                "admin", graph);

        String graphJson = WorkflowInstanceAssembler.toDO(instance).getGraphJson();
        WorkflowInstance restored = WorkflowInstanceAssembler.toDomain(WorkflowInstanceAssembler.toDO(instance));

        TestIo.input("instanceId", instance.getId());
        TestIo.output("graphJsonLength", graphJson.length());
        TestIo.output("restoredNestingDepth", restored.getGraph().maxNestingDepth());

        assertNotNull(graphJson);
        assertEquals(3, restored.getGraph().getNodes().size());
        WorkflowEdgeSpec backEdge = restored.getGraph().getEdges().get(1);
        assertTrue(backEdge.isBackEdge());
        assertEquals(3, backEdge.getLoopControl().maxIterations());
        assertNotNull(restored.getGraph().getNodes().get(2).getConfig().get("command"));
    }
}
