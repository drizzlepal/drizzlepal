package com.drizzlepal.domains.tag.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotBlank;

public class TagMergeInfraRequest implements InfrastructureRequest {

    /**
     * 待合并的源标签ID。
     */
    @NotBlank
    private String sourceId;

    /**
     * 合并的目标标签ID。
     */
    @NotBlank
    private String targetId;

    /** 获取待合并的源标签ID。 */
    public String getSourceId() {
        return sourceId;
    }

    /** 设置待合并的源标签ID。 */
    public void setSourceId(String sourceId) {
        this.sourceId = sourceId;
    }

    /** 获取合并的目标标签ID。 */
    public String getTargetId() {
        return targetId;
    }

    /** 设置合并的目标标签ID。 */
    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

}
