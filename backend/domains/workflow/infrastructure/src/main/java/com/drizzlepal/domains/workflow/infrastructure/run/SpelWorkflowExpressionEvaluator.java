package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.Map;

import com.drizzlepal.domains.workflow.infrastructure.exception.WorkflowExpressionException;

import org.springframework.context.expression.MapAccessor;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

/**
 * 基于 SpEL 的表达式求值实现。
 *
 * <p>
 * 条件表达式（如 {@code CLASSIFY.choice == 'SEARCH'}）与模板片段（{@code #{...}}）均以「节点 key →
 * 输出」的上下文为求值根对象， 属性访问自动下钻 map 键与值。
 * </p>
 */
@Component
public class SpelWorkflowExpressionEvaluator implements WorkflowExpressionEvaluator {

    private static final String TEMPLATE_PREFIX = "#{";

    private static final String TEMPLATE_SUFFIX = "}";

    private final ExpressionParser parser = new SpelExpressionParser();

    private final org.springframework.expression.ParserContext templateContext = templateContext(TEMPLATE_PREFIX,
            TEMPLATE_SUFFIX);

    private static org.springframework.expression.ParserContext templateContext(String prefix, String suffix) {
        return new org.springframework.expression.common.TemplateParserContext(prefix, suffix);
    }

    /** 以「节点 key → 输出」Map 为根求值上下文，放行 Map 属性下钻。 */
    private StandardEvaluationContext evaluationContext(Map<String, Object> context) {
        StandardEvaluationContext evaluation = new StandardEvaluationContext(context);
        evaluation.addPropertyAccessor(new MapAccessor());
        return evaluation;
    }

    @Override
    public boolean evaluate(String expression, Map<String, Object> context) {
        if (expression == null || expression.isBlank()) {
            throw new WorkflowExpressionException("条件表达式为空");
        }
        Object value;
        try {
            value = parser.parseExpression(expression).getValue(evaluationContext(context));
        } catch (Exception e) {
            throw new WorkflowExpressionException("条件表达式求值失败: " + expression, e);
        }
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString());
    }

    @Override
    public String renderTemplate(String template, Map<String, Object> context) {
        if (template == null || !template.contains(TEMPLATE_PREFIX)) {
            return template == null ? "" : template;
        }
        Object value;
        try {
            value = parser.parseExpression(template, templateContext).getValue(evaluationContext(context));
        } catch (Exception e) {
            throw new WorkflowExpressionException("模板渲染失败: " + template, e);
        }
        return value == null ? "" : String.valueOf(value);
    }

    @Override
    public Object evaluateValue(String expression, Map<String, Object> context) {
        if (expression == null) {
            return null;
        }
        String expr = expression.trim();
        if (expr.startsWith(TEMPLATE_PREFIX) && expr.endsWith(TEMPLATE_SUFFIX)) {
            expr = expr.substring(TEMPLATE_PREFIX.length(), expr.length() - TEMPLATE_SUFFIX.length()).trim();
        }
        if (expr.isEmpty()) {
            return null;
        }
        try {
            return parser.parseExpression(expr).getValue(evaluationContext(context));
        } catch (Exception e) {
            throw new WorkflowExpressionException("映射表达式求值失败: " + expression, e);
        }
    }
}