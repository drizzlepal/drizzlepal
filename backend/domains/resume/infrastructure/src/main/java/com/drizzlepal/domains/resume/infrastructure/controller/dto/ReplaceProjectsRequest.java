package com.drizzlepal.domains.resume.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureRequest;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** 替换简历项目经历请求。 */
public class ReplaceProjectsRequest implements InfrastructureRequest {

    @NotNull
    private List<String> projectIds;

    public List<String> getProjectIds() {
        return projectIds;
    }

    public void setProjectIds(List<String> projectIds) {
        this.projectIds = projectIds;
    }

}
