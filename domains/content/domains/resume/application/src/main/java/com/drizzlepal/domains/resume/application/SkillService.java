package com.drizzlepal.domains.resume.application;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.command.CreateSkillCommand;
import com.drizzlepal.domains.resume.application.command.UpdateSkillCommand;
import com.drizzlepal.domains.resume.application.result.SkillResult;

/** 技能应用服务。 */
public interface SkillService extends ApplicationService {

    SkillResult create(CreateSkillCommand command, String ownerId);

    SkillResult update(UpdateSkillCommand command, String ownerId);

    void delete(String id, String ownerId);

    List<SkillResult> list(String keyword, String category, String ownerId);

    SkillResult findById(String id, String ownerId);

    void replaceKnowledge(String skillId, List<String> knowledgeIds, String ownerId);

}
