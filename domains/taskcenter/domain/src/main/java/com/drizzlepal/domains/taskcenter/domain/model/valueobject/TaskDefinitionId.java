package com.drizzlepal.domains.taskcenter.domain.model.valueobject;

import java.util.Objects;

/** 任务模板标识。 */
public final class TaskDefinitionId {

    private final String value;

    public TaskDefinitionId(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("任务模板标识不能为空");
        }
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TaskDefinitionId that)) {
            return false;
        }
        return value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }

}
