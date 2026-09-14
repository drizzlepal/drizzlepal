package com.drizzlepal.domains.auth.application.admin;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.admin.command.CreateSettingCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateSettingTagsCommand;
import com.drizzlepal.domains.auth.application.admin.result.SettingResult;
import com.drizzlepal.domains.auth.domain.exception.SettingCodeDuplicateException;
import com.drizzlepal.domains.auth.domain.exception.SettingNotFoundException;
import com.drizzlepal.domains.auth.domain.model.aggregate.Setting;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCode;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingId;
import com.drizzlepal.domains.auth.domain.repository.SettingRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

/** 设置项管理服务实现。 */
public class SettingAdminServiceImpl extends AbstractApplicationService implements SettingAdminService {

    private final SettingRepository settingRepository;

    private final AuthorizationService authorizationService;

    private final DomainLogger domainLogger;

    /**
     * 构造设置管理服务。
     *
     * @param settingRepository
     *        设置仓储
     * @param authorizationService
     *        授权服务
     * @param domainLogger
     *        领域日志
     */
    public SettingAdminServiceImpl(SettingRepository settingRepository, AuthorizationService authorizationService,
            DomainLogger domainLogger) {
        this.settingRepository = settingRepository;
        this.authorizationService = authorizationService;
        this.domainLogger = domainLogger;
    }

    @Override
    public SettingResult create(CreateSettingCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.create");

        if (settingRepository.existsByCodeExcludeId(command.code(), null)) {
            throw new SettingCodeDuplicateException(command.code());
        }

        Setting setting = new Setting(new SettingId(java.util.UUID.randomUUID().toString()),
                new SettingCode(command.code()), command.name(), command.description(), command.settingType(),
                command.options(), command.placeholder(), command.required(), command.sort());
        setting.markCreated(operatorId);
        setting.markUpdated(operatorId);

        Setting saved = settingRepository.save(setting);
        domainLogger.operation("创建设置项 operatorId={} code={}", operatorId, command.code());
        return toResult(saved);
    }

    @Override
    public SettingResult update(UpdateSettingCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.update");

        Setting setting = settingRepository.findById(new SettingId(command.id()))
                .orElseThrow(() -> new SettingNotFoundException(command.id()));

        if (command.name() != null) {
            setting.setName(command.name());
        }
        if (command.description() != null) {
            setting.setDescription(command.description());
        }
        if (command.settingType() != null) {
            // settingType 不允许修改
        }
        if (command.options() != null) {
            setting.setOptions(command.options());
        }
        if (command.placeholder() != null) {
            setting.setPlaceholder(command.placeholder());
        }
        setting.setRequired(command.required());
        setting.setSort(command.sort());
        setting.markUpdated(operatorId);

        Setting saved = settingRepository.save(setting);
        domainLogger.operation("更新设置项 operatorId={} id={}", operatorId, command.id());
        return toResult(saved);
    }

    @Override
    public void delete(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.delete");
        settingRepository.deleteById(new SettingId(id), operatorId);
        domainLogger.operation("删除设置项 operatorId={} id={}", operatorId, id);
    }

    @Override
    public SettingResult findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.detail");
        Setting setting = settingRepository.findById(new SettingId(id))
                .orElseThrow(() -> new SettingNotFoundException(id));
        return toResult(setting);
    }

    @Override
    public SettingResult findByCode(String code, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.detail");
        Setting setting = settingRepository.findByCode(code).orElseThrow(() -> new SettingNotFoundException(code));
        return toResult(setting);
    }

    @Override
    public List<SettingResult> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.page");
        return settingRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public List<SettingResult> findByTagId(String tagId, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.page");
        return settingRepository.findByTagId(tagId).stream().map(this::toResult).toList();
    }

    @Override
    public void updateTags(UpdateSettingTagsCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.tags");
        Setting setting = settingRepository.findById(new SettingId(command.settingId()))
                .orElseThrow(() -> new SettingNotFoundException(command.settingId()));
        setting.setTagIds(command.tagIds());
        settingRepository.save(setting);
        domainLogger.operation("更新设置项标签 operatorId={} settingId={}", operatorId, command.settingId());
    }

    @Override
    public List<String> getTagIds(String settingId, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.tags");
        Setting setting = settingRepository.findById(new SettingId(settingId))
                .orElseThrow(() -> new SettingNotFoundException(settingId));
        return new ArrayList<>(setting.getTagIds());
    }

    private SettingResult toResult(Setting setting) {
        return new SettingResult(setting.getId().getValue(), setting.getCode().getValue(), setting.getName(),
                setting.getDescription(), setting.getSettingType(), setting.getOptions(), setting.getPlaceholder(),
                setting.isRequired(), setting.getSort(), setting.getTagIds(), setting.getCreatedBy(),
                setting.getUpdatedBy(), setting.getCreatedAt(), setting.getUpdatedAt());
    }

}
