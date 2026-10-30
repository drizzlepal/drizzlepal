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

    ResumeDomainAggregate save(ResumeDomainAggregate resume);

    Optional<ResumeDomainAggregate> findById(ResumeIdDomainValueObj id);

    void deleteById(ResumeIdDomainValueObj id);

    PageResult<ResumeDomainAggregate> findPage(String ownerId, String keyword, String status, int page, int size);

    List<String> resumeSkillIds(String resumeId);

    List<String> resumeProjectIds(String resumeId);

    Map<String, List<String>> skillIdsByResumeIds(List<String> resumeIds);

    Map<String, List<String>> projectIdsByResumeIds(List<String> resumeIds);

    void replaceSkills(String resumeId, List<String> skillIds);

    void replaceProjects(String resumeId, List<String> projectIds);

    void deleteRelationsByResumeId(String resumeId);

}
