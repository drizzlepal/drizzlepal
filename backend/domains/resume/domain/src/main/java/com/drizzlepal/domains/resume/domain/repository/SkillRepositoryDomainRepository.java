package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;

/** 技能仓储：技能 CRUD、域内查询与技能-知识关联表读写。 */
public interface SkillRepositoryDomainRepository extends DomainRepository {

    /** 保存技能。 */
    SkillDomainAggregate save(SkillDomainAggregate skill);

    /** 按 ID 查找技能。 */
    Optional<SkillDomainAggregate> findById(SkillIdDomainValueObj id);

    /** 按 ID 批量查找技能。 */
    List<SkillDomainAggregate> findByIds(List<SkillIdDomainValueObj> ids);

    /** 按所属用户查找技能列表。 */
    List<SkillDomainAggregate> findByOwner(String ownerId, String keyword, String category);

    /** 按 ID 删除技能。 */
    void deleteById(SkillIdDomainValueObj id);

    /** 查找技能关联的知识条目 ID 列表。 */
    List<String> skillKnowledgeIds(String skillId);

    /** 按技能 ID 批量查找知识条目 ID 映射。 */
    Map<String, List<String>> knowledgeIdsBySkillIds(List<String> skillIds);

    /** 替换技能关联的知识条目。 */
    void replaceKnowledge(String skillId, List<String> knowledgeIds);

    /** 按技能 ID 删除关联关系。 */
    void deleteRelationsBySkillId(String skillId);

}
