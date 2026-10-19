package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.Map;

/**
 * 工作流表达式求值能力：边条件判定与节点上下文模板渲染。
 *
 * <p>
 * 求值上下文为实例的「节点 key → 节点输出」快照（见领域聚合的 contextSnapshot），
 * 因此条件可引用任意已成功节点的输出，跨节点数据流由此打通。
 * </p>
 */
public interface WorkflowExpressionEvaluator {

    /**
     * 判定边条件表达式是否成立。
     *
     * @param expression
     *        条件表达式（非空）
     * @param context
     *        执行上下文快照
     * @return 是否为真
     */
    boolean evaluate(String expression, Map<String, Object> context);

    /**
     * 将模板文本中的表达式片段替换为上下文实际值。
     *
     * <p>
     * 模板片段以 {@code #{...}} 包裹，如 {@code "请分析订单 #{GET_ORDER.result}"}； 无片段时原样返回。
     * </p>
     *
     * @param template
     *        模板文本（可为 null，返回空串）
     * @param context
     *        执行上下文快照
     * @return 渲染后的文本
     */
    String renderTemplate(String template, Map<String, Object> context);

    /**
     * 求值映射表达式并返回原始值（不强制转换为布尔/字符串）。
     *
     * <p>
     * 输入/输出映射（Input/Output Mapping）使用：表达式形如 {@code #{variables.orderId}}、
     * {@code #{steps.CREATE.output.amount}}；无 {@code #{...}} 包裹时按字面量处理。
     * </p>
     *
     * @param expression
     *        映射表达式（可为 null）
     * @param context
     *        执行上下文快照
     * @return 原始求值结果
     */
    Object evaluateValue(String expression, Map<String, Object> context);
}