package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateId;

/** 简历模板仓储：模板 CRUD 与内置+自定义模板查询。 */
public interface ResumeTemplateRepository extends DomainRepository {

    ResumeTemplate save(ResumeTemplate template);

    Optional<ResumeTemplate> findById(ResumeTemplateId id);

    List<ResumeTemplate> findByIds(List<ResumeTemplateId> ids);

    List<ResumeTemplate> findAll(String ownerId);

    void deleteById(ResumeTemplateId id);

}
