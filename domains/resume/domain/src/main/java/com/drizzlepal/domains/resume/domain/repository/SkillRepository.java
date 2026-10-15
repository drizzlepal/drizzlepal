package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.Skill;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillId;

/** 技能仓储：技能 CRUD、域内查询与技能-知识关联表读写。 */
public interface SkillRepository extends DomainRepository {

    Skill save(Skill skill);

    Optional<Skill> findById(SkillId id);

    List<Skill> findByIds(List<SkillId> ids);

    List<Skill> findByOwner(String ownerId, String keyword, String category);

    void deleteById(SkillId id);

    List<String> skillKnowledgeIds(String skillId);

    Map<String, List<String>> knowledgeIdsBySkillIds(List<String> skillIds);

    void replaceKnowledge(String skillId, List<String> knowledgeIds);

    void deleteRelationsBySkillId(String skillId);

}
