package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.LinkedHashMap;
import java.util.Map;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.workflow.infrastructure.exception.WorkflowExpressionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SpEL 条件求值与上下文模板渲染单元测试。
 */
class SpelWorkflowExpressionEvaluatorTest {

    private SpelWorkflowExpressionEvaluator evaluator;

    @BeforeEach
    void setUp() {
        evaluator = new SpelWorkflowExpressionEvaluator();
    }

    @Test
    void shouldEvaluateTrueCondition() {
        Map<String, Object> root = buildRoot(Map.of("CLASSIFY", stepOutput(Map.of("choice", "SEARCH"))));
        TestIo.input("expression", "steps.CLASSIFY.output.choice == 'SEARCH'");
        TestIo.output("matched", evaluator.evaluate("steps.CLASSIFY.output.choice == 'SEARCH'", root));
        assertTrue(evaluator.evaluate("steps.CLASSIFY.output.choice == 'SEARCH'", root));
    }

    @Test
    void shouldEvaluateFalseCondition() {
        Map<String, Object> root = buildRoot(Map.of("CLASSIFY", stepOutput(Map.of("choice", "REFUND"))));
        TestIo.output("matched", evaluator.evaluate("steps.CLASSIFY.output.choice == 'SEARCH'", root));
        assertFalse(evaluator.evaluate("steps.CLASSIFY.output.choice == 'SEARCH'", root));
    }

    @Test
    void shouldReturnFalseForMissingKey() {
        Map<String, Object> root = buildRoot(Map.of());
        assertThrows(WorkflowExpressionException.class, () -> evaluator.evaluate("steps.GHOST.output.x == 1", root));
        TestIo.input("expression", "steps.GHOST.output.x == 1");
        TestIo.output("throwType", WorkflowExpressionException.class.getSimpleName());
    }

    @Test
    void shouldRejectBlankExpression() {
        assertThrows(WorkflowExpressionException.class, () -> evaluator.evaluate("   ", Map.of()));
        TestIo.input("expression", "blank");
        TestIo.output("throwType", WorkflowExpressionException.class.getSimpleName());
    }

    @Test
    void shouldParseNonBooleanResult() {
        assertFalse(evaluator.evaluate("1 + 1 == 3", Map.of()));
        TestIo.input("expression", "1 + 1 == 3");
        TestIo.output("matched", false);
    }

    @Test
    void shouldRenderTemplateWithContext() {
        Map<String, Object> root = buildRoot(Map.of("GET_ORDER", stepOutput(Map.of("orderId", "NO-10086"))));
        TestIo.input("template", "查询 #{steps.GET_ORDER.output.orderId}");
        String rendered = evaluator.renderTemplate("查询 #{steps.GET_ORDER.output.orderId}", root);
        TestIo.output("rendered", rendered);
        assertEquals("查询 NO-10086", rendered);
    }

    @Test
    void shouldPassThroughTemplateWithoutFragment() {
        TestIo.input("template", "固定文本");
        TestIo.output("rendered", evaluator.renderTemplate("固定文本", Map.of()));
        assertEquals("固定文本", evaluator.renderTemplate("固定文本", Map.of()));
    }

    @Test
    void shouldRenderNullTemplateToEmpty() {
        TestIo.input("template", null);
        TestIo.output("rendered", evaluator.renderTemplate(null, Map.of()));
        assertEquals("", evaluator.renderTemplate(null, Map.of()));
    }

    @Test
    void shouldEvaluateInputVariableExpression() {
        Map<String, Object> root = Map.of("input", Map.of("userId", "U-42"), "variables", Map.of(), "steps", Map.of(),
                "system", Map.of());
        TestIo.input("expression", "input.userId == 'U-42'");
        assertTrue(evaluator.evaluate("input.userId == 'U-42'", root));
    }

    @Test
    void shouldEvaluateVariableExpression() {
        Map<String, Object> root = Map.of("input", Map.of(), "variables", Map.of("orderId", "ORD-999"), "steps",
                Map.of(), "system", Map.of());
        TestIo.input("expression", "variables.orderId == 'ORD-999'");
        assertTrue(evaluator.evaluate("variables.orderId == 'ORD-999'", root));
    }

    private Map<String, Object> buildRoot(Map<String, Map<String, Object>> steps) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("input", Map.of());
        root.put("variables", Map.of());
        root.put("steps", steps);
        root.put("system", Map.of());
        return root;
    }

    private Map<String, Object> stepOutput(Map<String, Object> output) {
        Map<String, Object> step = new LinkedHashMap<>();
        step.put("status", "SUCCEEDED");
        step.put("output", output);
        step.put("error", null);
        step.put("attempts", 1);
        return step;
    }
}
