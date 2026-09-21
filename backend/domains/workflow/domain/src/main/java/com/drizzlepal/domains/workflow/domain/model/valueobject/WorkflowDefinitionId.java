package com.drizzlepal.domains.workflow.domain.model.valueobject;

/** 流程定义标识。 */
public class WorkflowDefinitionId {

    private final String value;

    /**
     * 构造流程定义标识。
     *
     * @param value
     *        标识值，不能为空或空白
     */
    public WorkflowDefinitionId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("流程定义标识不能为空");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }
}