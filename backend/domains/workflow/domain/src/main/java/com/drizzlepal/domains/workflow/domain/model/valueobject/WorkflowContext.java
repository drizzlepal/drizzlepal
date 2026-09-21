package com.drizzlepal.domains.workflow.domain.model.valueobject;

import java.io.Serializable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 工作流执行上下文（值对象）：执行期唯一数据总线，求值器/模板/边条件的求值根。
 *
 * <p>
 * 四层结构，统一作为表达式与 Input/Output Mapping 的根：
 * </p>
 *
 * <ul>
 * <li>{@code input} —— 实例入参（创建时固定，只读）；</li>
 * <li>{@code variables} —— 跨节点共享变量（可变，Output Mapping 写回）；</li>
 * <li>{@code steps} —— 每节点执行结果（{@code steps.CLASSIFY.output.choice}
 * 等，只读视图）；</li>
 * <li>{@code system} —— 实例元数据（实例ID/定义ID/触发来源/操作人等）。</li>
 * </ul>
 *
 * <p>
 * 以 {@link #root()} 投影为扁平根 {@code Map}，配合基础设施的 {@code MapAccessor}——故边条件形如
 * {@code steps.CLASSIFY.output.choice == 'SEARCH'}、模板形如
 * {@code #{steps.CREATE.output.orderId}}。
 * </p>
 */
public class WorkflowContext implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Map<String, Object> input;

    private final Map<String, Object> variables;

    private final Map<String, Map<String, Object>> steps;

    private final Map<String, Object> system;

    /**
     * 全部构造（保持不可变语义：入参与 system 不可变，variables 为可变写回层，steps 仅重建用）。
     */
    public WorkflowContext(Map<String, Object> input, Map<String, Object> variables,
            Map<String, Map<String, Object>> steps, Map<String, Object> system) {
        this.input = input == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(input));
        this.variables = variables == null ? new LinkedHashMap<>() : new LinkedHashMap<>(variables);
        this.steps = steps == null ? new LinkedHashMap<>() : new LinkedHashMap<>(steps);
        this.system = system == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(system));
    }

    /**
     * 空上下文。
     */
    public static WorkflowContext empty() {
        return new WorkflowContext(Map.of(), new LinkedHashMap<>(), Map.of(), Map.of());
    }

    /**
     * 仅给定入参的上下文（其余层为空）。
     */
    public static WorkflowContext ofInput(Map<String, Object> input) {
        return new WorkflowContext(input, new LinkedHashMap<>(), Map.of(), Map.of());
    }

    public Map<String, Object> getInput() {
        return input;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public Map<String, Map<String, Object>> getSteps() {
        return steps;
    }

    public Map<String, Object> getSystem() {
        return system;
    }

    /**
     * 投影为求值器根 Map（四层同名键）。
     */
    public Map<String, Object> root() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("input", input);
        root.put("variables", variables);
        root.put("steps", steps);
        root.put("system", system);
        return root;
    }

    /**
     * 写入变量（variables 层）。
     */
    public void setVariable(String key, Object value) {
        variables.put(key, value);
    }

    public Object getVariable(String key) {
        return variables.get(key);
    }

    /**
     * 读取指定节点的输出（steps 层，仅当节点存在时）。
     */
    public Object stepOutput(String nodeKey, String field) {
        Map<String, Object> step = steps.get(nodeKey);
        if (step == null) {
            return null;
        }
        Object output = step.get("output");
        if (output instanceof Map<?, ?> map) {
            return map.get(field);
        }
        return null;
    }

    /**
     * 写入指定节点输出（steps 层，供 Output Mapping 写回；仅内部/重建使用）。
     */
    public void setStepOutput(String nodeKey, Map<String, Object> output) {
        Map<String, Object> step = steps.computeIfAbsent(nodeKey, k -> new LinkedHashMap<>());
        step.put("output", output == null ? new LinkedHashMap<>() : new LinkedHashMap<>(output));
    }

    /**
     * 写入节点输出的单个字段（路径形如 steps 层的节点输出字段）。
     */
    public void setStepField(String nodeKey, String field, Object value) {
        Map<String, Object> step = steps.computeIfAbsent(nodeKey, k -> new LinkedHashMap<>());
        Map<String, Object> output = new LinkedHashMap<>();
        Object existing = step.get("output");
        if (existing instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                output.put(String.valueOf(entry.getKey()), entry.getValue());
            }
        }
        output.put(field, value);
        step.put("output", output);
    }

    /**
     * 记录节点状态（steps 层，供重建/事件复盘使用）。
     */
    public void recordStep(String nodeKey, Map<String, Object> step) {
        steps.put(nodeKey, step);
    }
}
