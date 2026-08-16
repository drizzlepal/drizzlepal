package com.drizzlepal.domains.auth.application.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.service.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingEntry;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.repository.SettingEntryRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

class SystemSettingAdminServiceImplTest {

    private SettingEntryRepository repository;

    private AuthorizationService authorizationService;

    private SystemSettingAdminServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(SettingEntryRepository.class);
        authorizationService = mock(AuthorizationService.class);
        service = new SystemSettingAdminServiceImpl(repository, authorizationService, mock(DomainLogger.class));
    }

    @Test
    void getSystemSettingReturnsEmptySystemScopeWhenMissing() {
        when(repository.findSystem("ui.appearance")).thenReturn(Optional.empty());

        var result = service.getSystemSetting("ui.appearance", "admin-1");

        TestIo.input("operatorId", "admin-1");
        TestIo.output("scopeType", result.getScopeType());
        assertEquals("SYSTEM", result.getScopeType());
        verify(authorizationService).ensureResourceGranted("admin-1", "api.admin.system-settings.detail");
    }

    @Test
    void updateSystemSettingSavesSetting() {
        SettingEntry saved = new SettingEntry("ui.appearance", SettingScopeType.SYSTEM, null,
                "{\"themeMode\":\"dark\"}");
        when(repository.save(any())).thenReturn(saved);

        var result = service.updateSystemSetting(new UpdateSettingCommand("ui.appearance", "{\"themeMode\":\"dark\"}"),
                "admin-1");

        TestIo.input("operatorId", "admin-1");
        TestIo.output("key", result.getKey());
        TestIo.output("valueJson", result.getValueJson());
        assertEquals("ui.appearance", result.getKey());
        assertEquals("{\"themeMode\":\"dark\"}", result.getValueJson());
        verify(authorizationService).ensureResourceGranted("admin-1", "api.admin.system-settings.update");
    }

}
