package com.drizzlepal.domains.resume.infrastructure.controller.request;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotNull;

/** 替换简历项目经历请求。 */
public class ReplaceProjectsInfraRequest implements InfrastructureRequest {

    /**
     * 项目经历 ID 列表。
     */
    @NotNull
    private List<String> projectIds;

    /** 获取项目经历 ID 列表。 */
    public List<String> getProjectIds() {
        return projectIds;
    }

    /** 设置项目经历 ID 列表。 */
    public void setProjectIds(List<String> projectIds) {
        this.projectIds = projectIds;
    }

}
