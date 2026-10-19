package com.drizzlepal.domains.resume.application;

import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.command.CreateTemplateCommand;
import com.drizzlepal.domains.resume.application.command.UpdateTemplateCommand;
import com.drizzlepal.domains.resume.application.result.ResultMapper;
import com.drizzlepal.domains.resume.application.result.TemplateResult;
import com.drizzlepal.domains.resume.domain.exception.BuiltinTemplateOperationException;
import com.drizzlepal.domains.resume.domain.exception.ResumeTemplateNotFoundException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateId;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepository;

/** 简历模板应用服务实现：内置 + 自定义模板列表，自定义模板 CRUD，内置模板只读。 */
public class TemplateServiceImpl extends AbstractApplicationService implements TemplateService {

    private final ResumeTemplateRepository templateRepository;

    private final DomainLogger domainLogger;

    /**
     * 构造模板应用服务。
     *
     * @param templateRepository
     *        模板仓储
     * @param domainLogger
     *        领域日志
     */
    public TemplateServiceImpl(ResumeTemplateRepository templateRepository, DomainLogger domainLogger) {
        this.templateRepository = templateRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public List<TemplateResult> list(String ownerId) {
        return templateRepository.findAll(ownerId).stream().map(ResultMapper::toTemplateResult).toList();
    }

    @Override
    public TemplateResult create(CreateTemplateCommand command, String ownerId) {
        ResumeTemplate template = new ResumeTemplate(new ResumeTemplateId(UUID.randomUUID().toString()), ownerId,
                command.getName(), command.getDescription(), command.getLayout(), false);
        template = templateRepository.save(template);
        domainLogger.operation("创建自定义模板 templateId={} ownerId={} name={}", template.getId().getValue(), ownerId,
                template.getName());
        return ResultMapper.toTemplateResult(template);
    }

    @Override
    public TemplateResult update(UpdateTemplateCommand command, String ownerId) {
        ResumeTemplate template = requireOwnedTemplate(command.getId(), ownerId);
        template.setName(command.getName());
        template.setDescription(command.getDescription());
        template.setLayoutJson(command.getLayout());
        template = templateRepository.save(template);
        domainLogger.operation("更新自定义模板 templateId={} ownerId={} name={}", template.getId().getValue(), ownerId,
                template.getName());
        return ResultMapper.toTemplateResult(template);
    }

    @Override
    public void delete(String id, String ownerId) {
        ResumeTemplate template = requireOwnedTemplate(id, ownerId);
        templateRepository.deleteById(template.getId());
        domainLogger.operation("删除自定义模板 templateId={} ownerId={}", template.getId().getValue(), ownerId);
    }

    private ResumeTemplate requireOwnedTemplate(String id, String ownerId) {
        ResumeTemplate template = templateRepository.findById(new ResumeTemplateId(id))
                .orElseThrow(() -> new ResumeTemplateNotFoundException(id));
        if (template.isBuiltin()) {
            throw new BuiltinTemplateOperationException(id);
        }
        if (template.getOwnerId() == null || !template.getOwnerId().equals(ownerId)) {
            throw new ResumeTemplateNotFoundException(id);
        }
        return template;
    }

}
