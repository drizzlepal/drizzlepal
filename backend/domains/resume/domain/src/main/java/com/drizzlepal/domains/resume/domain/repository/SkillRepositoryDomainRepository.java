package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;

/** 技能仓储：技能 CRUD、域内查询与技能-知识关联表读写。 */
public interface SkillRepositoryDomainRepository extends DomainRepository {

    SkillDomainAggregate save(SkillDomainAggregate skill);

    Optional<SkillDomainAggregate> findById(SkillIdDomainValueObj id);

    List<SkillDomainAggregate> findByIds(List<SkillIdDomainValueObj> ids);

    List<SkillDomainAggregate> findByOwner(String ownerId, String keyword, String category);

    void deleteById(SkillIdDomainValueObj id);

    List<String> skillKnowledgeIds(String skillId);

    Map<String, List<String>> knowledgeIdsBySkillIds(List<String> skillIds);

    void replaceKnowledge(String skillId, List<String> knowledgeIds);

    void deleteRelationsBySkillId(String skillId);

}
