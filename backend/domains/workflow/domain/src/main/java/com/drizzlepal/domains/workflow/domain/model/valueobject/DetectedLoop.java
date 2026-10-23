package com.drizzlepal.domains.workflow.domain.model.valueobject;

import java.util.List;

import com.drizzlepal.domains.workflow.domain.model.WorkflowEdgeSpec;

/**
 * 检测到的环信息。
 */
public record DetectedLoop(String header, List<String> nodes, List<String> exitEdges,
        WorkflowEdgeSpec.LoopControl loopControl, List<String> nestedIslands) {}
