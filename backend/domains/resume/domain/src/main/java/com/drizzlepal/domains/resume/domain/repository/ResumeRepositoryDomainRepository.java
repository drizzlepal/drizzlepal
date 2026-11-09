package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;

/** 简历仓储：主档 CRUD、分页查询与技能/项目关联表读写。 */
public interface ResumeRepositoryDomainRepository extends DomainRepository {

    /** 保存简历。 */
    ResumeDomainAggregate save(ResumeDomainAggregate resume);

    /** 按 ID 查找简历。 */
    Optional<ResumeDomainAggregate> findById(ResumeIdDomainValueObj id);

    /** 按 ID 删除简历。 */
    void deleteById(ResumeIdDomainValueObj id);

    /** 分页查询简历。 */
    PageResult<ResumeDomainAggregate> findPage(String ownerId, String keyword, String status, int page, int size);

    /** 查找简历关联的技能 ID 列表。 */
    List<String> resumeSkillIds(String resumeId);

    /** 查找简历关联的项目 ID 列表。 */
    List<String> resumeProjectIds(String resumeId);

    /** 按简历 ID 批量查找技能 ID 映射。 */
    Map<String, List<String>> skillIdsByResumeIds(List<String> resumeIds);

    /** 按简历 ID 批量查找项目 ID 映射。 */
    Map<String, List<String>> projectIdsByResumeIds(List<String> resumeIds);

    /** 替换简历关联的技能。 */
    void replaceSkills(String resumeId, List<String> skillIds);

    /** 替换简历关联的项目。 */
    void replaceProjects(String resumeId, List<String> projectIds);

    /** 按简历 ID 删除关联关系。 */
    void deleteRelationsByResumeId(String resumeId);

}
