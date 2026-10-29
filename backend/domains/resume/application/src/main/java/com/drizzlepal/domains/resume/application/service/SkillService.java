package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateSkillCommand;
import com.drizzlepal.domains.resume.application.dto.SkillResult;
import com.drizzlepal.domains.resume.application.dto.UpdateSkillCommand;

/** 技能应用服务。 */
public interface SkillService extends ApplicationService {

    SkillResult create(CreateSkillCommand command, String ownerId);

    SkillResult update(UpdateSkillCommand command, String ownerId);

    void delete(String id, String ownerId);

    List<SkillResult> list(String keyword, String category, String ownerId);

    SkillResult findById(String id, String ownerId);

    void replaceKnowledge(String skillId, List<String> knowledgeIds, String ownerId);

}
