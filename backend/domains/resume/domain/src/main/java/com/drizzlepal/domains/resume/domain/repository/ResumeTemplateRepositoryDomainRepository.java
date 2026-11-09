package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;

/** 简历模板仓储：模板 CRUD 与内置+自定义模板查询。 */
public interface ResumeTemplateRepositoryDomainRepository extends DomainRepository {

    /** 保存简历模板。 */
    ResumeTemplateDomainAggregate save(ResumeTemplateDomainAggregate template);

    /** 按 ID 查找简历模板。 */
    Optional<ResumeTemplateDomainAggregate> findById(ResumeTemplateIdDomainValueObj id);

    /** 按 ID 批量查找简历模板。 */
    List<ResumeTemplateDomainAggregate> findByIds(List<ResumeTemplateIdDomainValueObj> ids);

    /** 按所属用户查找所有模板。 */
    List<ResumeTemplateDomainAggregate> findAll(String ownerId);

    /** 按 ID 删除简历模板。 */
    void deleteById(ResumeTemplateIdDomainValueObj id);

}
