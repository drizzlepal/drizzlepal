package com.drizzlepal.domains.resume.infrastructure.controller.request;

import java.util.List;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotNull;

/** 替换简历技能请求。 */
public class ReplaceSkillsInfraRequest implements InfrastructureRequest {

    /**
     * 技能 ID 列表。
     */
    @NotNull
    private List<String> skillIds;

    /** 获取技能 ID 列表。 */
    public List<String> getSkillIds() {
        return skillIds;
    }

    /** 设置技能 ID 列表。 */
    public void setSkillIds(List<String> skillIds) {
        this.skillIds = skillIds;
    }

}
