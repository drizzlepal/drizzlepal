package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;

/** 知识条目仓储：知识 CRUD、域内查询与技能-知识关联表读写。 */
public interface KnowledgeEntryRepositoryDomainRepository extends DomainRepository {

    /** 保存知识条目。 */
    KnowledgeEntryDomainAggregate save(KnowledgeEntryDomainAggregate entry);

    /** 按 ID 查找知识条目。 */
    Optional<KnowledgeEntryDomainAggregate> findById(KnowledgeEntryIdDomainValueObj id);

    /** 按 ID 批量查找知识条目。 */
    List<KnowledgeEntryDomainAggregate> findByIds(List<KnowledgeEntryIdDomainValueObj> ids);

    /** 按所属用户查找知识条目列表。 */
    List<KnowledgeEntryDomainAggregate> findByOwner(String ownerId, String keyword, String skillId);

    /** 按 ID 删除知识条目。 */
    void deleteById(KnowledgeEntryIdDomainValueObj id);

    /** 查找知识条目关联的技能 ID 列表。 */
    List<String> knowledgeSkillIds(String knowledgeId);

    /** 按知识条目 ID 批量查找技能 ID 映射。 */
    Map<String, List<String>> skillIdsByKnowledgeIds(List<String> knowledgeIds);

    /** 替换知识条目关联的技能。 */
    void replaceKnowledgeSkills(String knowledgeId, List<String> skillIds);

    /** 按知识条目 ID 删除关联关系。 */
    void deleteRelationsByKnowledgeId(String knowledgeId);

}
