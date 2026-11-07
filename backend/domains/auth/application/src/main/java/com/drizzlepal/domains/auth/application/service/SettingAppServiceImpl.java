package com.drizzlepal.domains.auth.application.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.auth.application.dto.CreateSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateSettingTagsAppDto;
import com.drizzlepal.domains.auth.domain.exception.SettingCodeDuplicateExceptionDomainException;
import com.drizzlepal.domains.auth.domain.exception.SettingNotFoundExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCodeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.SettingRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 设置项管理服务实现。 */
public class SettingAppServiceImpl implements SettingAppService, ApplicationService {

    /**
     * 设置仓储
     */
    private final SettingRepositoryDomainRepository settingRepository;

    /**
     * 授权服务
     */
    private final AuthorizationAppService authorizationService;

    /**
     * 领域日志
     */
    private final DomainLogger domainLogger;

    /**
     * 构造设置管理服务。
     *
     * @param settingRepository    设置仓储
     * @param authorizationService 授权服务
     * @param domainLogger         领域日志
     */
    public SettingAppServiceImpl(SettingRepositoryDomainRepository settingRepository,
            AuthorizationAppService authorizationService, DomainLogger domainLogger) {
        this.settingRepository = settingRepository;
        this.authorizationService = authorizationService;
        this.domainLogger = domainLogger;
    }

    @Override
    public SettingAppDto create(CreateSettingAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.create");

        if (settingRepository.existsByCodeExcludeId(command.getCode(), null)) {
            throw new SettingCodeDuplicateExceptionDomainException(command.getCode());
        }

        SettingDomainAggregate setting = new SettingDomainAggregate(
                new SettingIdDomainValueObj(java.util.UUID.randomUUID().toString()),
                new SettingCodeDomainValueObj(command.getCode()), command.getName(), command.getDescription(),
                command.getSettingType(), command.getOptions(), command.getPlaceholder(), command.isRequired(), command.getSort());
        setting.markCreated(operatorId);
        setting.markUpdated(operatorId);

        SettingDomainAggregate saved = settingRepository.save(setting);
        domainLogger.trace(System.currentTimeMillis() - start, "创建设置项",
                Map.of("operatorId", operatorId, "code", command.getCode()));
        return toResult(saved);
    }

    @Override
    public SettingAppDto update(UpdateSettingAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.update");
        SettingDomainAggregate setting = settingRepository.findById(new SettingIdDomainValueObj(command.getId()))
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(command.getId()));

        if (command.getName() != null) {
            setting.setName(command.getName());
        }
        if (command.getDescription() != null) {
            setting.setDescription(command.getDescription());
        }
        if (command.getSettingType() != null) {
            // settingType 不允许修改
        }
        if (command.getOptions() != null) {
            setting.setOptions(command.getOptions());
        }
        if (command.getPlaceholder() != null) {
            setting.setPlaceholder(command.getPlaceholder());
        }
        setting.setRequired(command.isRequired());
        setting.setSort(command.getSort());
        setting.markUpdated(operatorId);

        SettingDomainAggregate saved = settingRepository.save(setting);
        domainLogger.trace(System.currentTimeMillis() - start, "更新设置项",
                Map.of("operatorId", operatorId, "id", command.getId()));
        return toResult(saved);
    }

    @Override
    public void delete(String id, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.delete");
        settingRepository.deleteById(new SettingIdDomainValueObj(id), operatorId);
        domainLogger.trace(System.currentTimeMillis() - start, "删除设置项", Map.of("operatorId", operatorId, "id", id));
    }

    @Override
    public SettingAppDto findById(String id, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.detail");
        SettingDomainAggregate setting = settingRepository.findById(new SettingIdDomainValueObj(id))
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(id));
        return toResult(setting);
    }

    @Override
    public SettingAppDto findByCode(String code, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.detail");
        SettingDomainAggregate setting = settingRepository.findByCode(code)
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(code));
        return toResult(setting);
    }

    @Override
    public List<SettingAppDto> findAll(String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.page");
        return settingRepository.findAll().stream().map(this::toResult).toList();
    }

    @Override
    public List<SettingAppDto> findByTagId(String tagId, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.page");
        return settingRepository.findByTagId(tagId).stream().map(this::toResult).toList();
    }

    @Override
    public void updateTags(UpdateSettingTagsAppDto command, String operatorId) {
        long start = System.currentTimeMillis();
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.tags");
        SettingDomainAggregate setting = settingRepository.findById(new SettingIdDomainValueObj(command.getSettingId()))
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(command.getSettingId()));
        setting.setTagIds(command.getTagIds());
        settingRepository.save(setting);
        domainLogger.trace(System.currentTimeMillis() - start, "更新设置项标签",
                Map.of("operatorId", operatorId, "settingId", command.getSettingId()));
    }

    @Override
    public List<String> getTagIds(String settingId, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.settings.tags");
        SettingDomainAggregate setting = settingRepository.findById(new SettingIdDomainValueObj(settingId))
                .orElseThrow(() -> new SettingNotFoundExceptionDomainException(settingId));
        return new ArrayList<>(setting.getTagIds());
    }

    private SettingAppDto toResult(SettingDomainAggregate setting) {
        return new SettingAppDto(setting.getId().getValue(), setting.getCode().getValue(), setting.getName(),
                setting.getDescription(), setting.getSettingType(), setting.getOptions(), setting.getPlaceholder(),
                setting.isRequired(), setting.getSort(), setting.getTagIds(), setting.getCreatedBy(),
                setting.getUpdatedBy(), setting.getCreatedAt(), setting.getUpdatedAt(), setting.toString());
    }

}
