package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;

/** 简历模板仓储：模板 CRUD 与内置+自定义模板查询。 */
public interface ResumeTemplateRepositoryDomainRepository extends DomainRepository {

    ResumeTemplateDomainAggregate save(ResumeTemplateDomainAggregate template);

    Optional<ResumeTemplateDomainAggregate> findById(ResumeTemplateIdDomainValueObj id);

    List<ResumeTemplateDomainAggregate> findByIds(List<ResumeTemplateIdDomainValueObj> ids);

    List<ResumeTemplateDomainAggregate> findAll(String ownerId);

    void deleteById(ResumeTemplateIdDomainValueObj id);

}
