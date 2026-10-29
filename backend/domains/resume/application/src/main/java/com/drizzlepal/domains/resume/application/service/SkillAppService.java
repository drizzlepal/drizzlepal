package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateSkillAppDto;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateSkillAppDto;

/** 技能应用服务。 */
public interface SkillAppService extends ApplicationService {

    SkillAppDto create(CreateSkillAppDto command, String ownerId);

    SkillAppDto update(UpdateSkillAppDto command, String ownerId);

    void delete(String id, String ownerId);

    List<SkillAppDto> list(String keyword, String category, String ownerId);

    SkillAppDto findById(String id, String ownerId);

    void replaceKnowledge(String skillId, List<String> knowledgeIds, String ownerId);

}
