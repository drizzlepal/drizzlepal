package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateSkillAppDto;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateSkillAppDto;

/** 技能应用服务。 */
public interface SkillAppService extends ApplicationService {

    /** 创建技能。 */
    SkillAppDto create(CreateSkillAppDto command, String ownerId);

    /** 更新技能。 */
    SkillAppDto update(UpdateSkillAppDto command, String ownerId);

    /** 按 ID 删除技能。 */
    void delete(String id, String ownerId);

    /** 查找技能列表。 */
    List<SkillAppDto> list(String keyword, String category, String ownerId);

    /** 按 ID 查找技能。 */
    SkillAppDto findById(String id, String ownerId);

    /** 替换知识关联。 */
    void replaceKnowledge(String skillId, List<String> knowledgeIds, String ownerId);

}
