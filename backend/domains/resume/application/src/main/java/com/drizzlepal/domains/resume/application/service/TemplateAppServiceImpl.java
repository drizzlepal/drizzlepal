package com.drizzlepal.domains.resume.application.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateTemplateAppDto;
import com.drizzlepal.domains.resume.application.assembler.ResultMapperAppAssembler;
import com.drizzlepal.domains.resume.application.dto.TemplateAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateTemplateAppDto;
import com.drizzlepal.domains.resume.domain.exception.BuiltinTemplateOperationExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.ResumeTemplateNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 简历模板应用服务实现：内置 + 自定义模板列表，自定义模板 CRUD，内置模板只读。 */
public class TemplateAppServiceImpl implements TemplateAppService, ApplicationService {

    /** 模板仓储。 */
    private final ResumeTemplateRepositoryDomainRepository templateRepository;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /**
     * 构造模板应用服务。
     *
     * @param templateRepository 模板仓储
     * @param domainLogger       领域日志
     */
    public TemplateAppServiceImpl(ResumeTemplateRepositoryDomainRepository templateRepository,
            DomainLogger domainLogger) {
        this.templateRepository = templateRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public List<TemplateAppDto> list(String ownerId) {
        return templateRepository.findAll(ownerId).stream().map(ResultMapperAppAssembler::toTemplateResult).toList();
    }

    @Override
    public TemplateAppDto create(CreateTemplateAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeTemplateDomainAggregate template = new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj(UUID.randomUUID().toString()), ownerId, command.getName(),
                command.getDescription(), command.getLayout(), false);
        template = templateRepository.save(template);
        domainLogger.trace(System.currentTimeMillis() - start, "创建自定义模板",
                Map.of("templateId", template.getId().getValue(), "ownerId", ownerId, "name", template.getName()));
        return ResultMapperAppAssembler.toTemplateResult(template);
    }

    @Override
    public TemplateAppDto update(UpdateTemplateAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeTemplateDomainAggregate template = requireOwnedTemplate(command.getId(), ownerId);
        template.setName(command.getName());
        template.setDescription(command.getDescription());
        template.setLayoutJson(command.getLayout());
        template = templateRepository.save(template);
        domainLogger.trace(System.currentTimeMillis() - start, "更新自定义模板",
                Map.of("templateId", template.getId().getValue(), "ownerId", ownerId, "name", template.getName()));
        return ResultMapperAppAssembler.toTemplateResult(template);
    }

    @Override
    public void delete(String id, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeTemplateDomainAggregate template = requireOwnedTemplate(id, ownerId);
        templateRepository.deleteById(template.getId());
        domainLogger.trace(System.currentTimeMillis() - start, "删除自定义模板",
                Map.of("templateId", template.getId().getValue(), "ownerId", ownerId));
    }

    private ResumeTemplateDomainAggregate requireOwnedTemplate(String id, String ownerId) {
        ResumeTemplateDomainAggregate template = templateRepository.findById(new ResumeTemplateIdDomainValueObj(id))
                .orElseThrow(() -> new ResumeTemplateNotFoundExceptionDomainException(id));
        if (template.isBuiltin()) {
            throw new BuiltinTemplateOperationExceptionDomainException(id);
        }
        if (template.getOwnerId() == null || !template.getOwnerId().equals(ownerId)) {
            throw new ResumeTemplateNotFoundExceptionDomainException(id);
        }
        return template;
    }

}
