package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;

import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.service.SettingServiceImpl;
import com.drizzlepal.domains.auth.application.service.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingEntry;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.repository.SettingEntryRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

public class SystemSettingAdminServiceImpl extends AbstractApplicationService implements SystemSettingAdminService {

    private final SettingEntryRepository settingEntryRepository;

    private final AuthorizationService authorizationService;

    private final DomainLogger domainLogger;

    public SystemSettingAdminServiceImpl(SettingEntryRepository settingEntryRepository,
            AuthorizationService authorizationService, DomainLogger domainLogger) {
        this.settingEntryRepository = settingEntryRepository;
        this.authorizationService = authorizationService;
        this.domainLogger = domainLogger;
    }

    @Override
    public SettingResult getSystemSetting(String key, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.system-settings.detail");
        SettingEntry settingEntry = settingEntryRepository.findSystem(key)
                .orElse(new SettingEntry(key, SettingScopeType.SYSTEM, null, null));
        return SettingServiceImpl.toResult(settingEntry);
    }

    @Override
    public SettingResult updateSystemSetting(UpdateSettingCommand command, String operatorId) {
        authorizationService.ensureResourceGranted(operatorId, "api.admin.system-settings.update");
        SettingEntry settingEntry = new SettingEntry(command.getKey(), SettingScopeType.SYSTEM, null,
                command.getValueJson());
        SettingEntry saved = settingEntryRepository.save(settingEntry);
        domainLogger.operation("更新系统设置 operatorId={} key={}", operatorId, command.getKey());
        return SettingServiceImpl.toResult(saved);
    }

}
