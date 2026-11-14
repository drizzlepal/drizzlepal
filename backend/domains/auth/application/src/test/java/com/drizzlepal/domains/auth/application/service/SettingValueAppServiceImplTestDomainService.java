package com.drizzlepal.domains.auth.application.service;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.auth.application.dto.EffectiveSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.EffectiveSettingsAppDto;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.domain.exception.SettingNotFoundExceptionDomainException;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingValueDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingCodeDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.SettingIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.SettingRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingValueRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SettingValueAppServiceImplTestDomainService {

    private SettingDomainAggregate setting() {
        SettingDomainAggregate setting = new SettingDomainAggregate(new SettingIdDomainValueObj("setting-1"),
                new SettingCodeDomainValueObj("site.title"), "站点标题", "描述", SettingTypeDomainEnum.JSON,
                "{}", "请输入", true, 1);
        setting.markCreated("admin");
        setting.markUpdated("admin");
        return setting;
    }

    private SettingValueDomainAggregate value(String id, SettingScopeTypeDomainEnum scope, String scopeId,
            String json) {
        SettingValueDomainAggregate value = new SettingValueDomainAggregate(id, "setting-1", scope, scopeId, json);
        value.markCreated(scopeId);
        value.markUpdated(scopeId);
        return value;
    }

    @Test
    void shouldGetUserSetting() {
        SettingRepositoryDomainRepository settingRepo = mock(SettingRepositoryDomainRepository.class);
        SettingValueRepositoryDomainRepository valueRepo = mock(SettingValueRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingValueAppServiceImpl service = new SettingValueAppServiceImpl(settingRepo, valueRepo, logger,
                new ObjectMapper());
        when(settingRepo.findByCode("site.title")).thenReturn(Optional.of(setting()));
        when(valueRepo.findUserValue("setting-1", "user-1"))
                .thenReturn(Optional.of(value("v-1", SettingScopeTypeDomainEnum.USER, "user-1", "{\"a\":1}")));
        TestIo.input("code", "site.title");
        TestIo.output("value", service.getUserSetting("site.title", "user-1").getValueJson());
        assertEquals("{\"a\":1}", service.getUserSetting("site.title", "user-1").getValueJson());
        when(valueRepo.findUserValue("setting-1", "user-2")).thenReturn(Optional.empty());
        assertNull(service.getUserSetting("site.title", "user-2").getValueJson());
        when(settingRepo.findByCode("missing")).thenReturn(Optional.empty());
        TestIo.output("exception", SettingNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SettingNotFoundExceptionDomainException.class, () -> service.getUserSetting("missing", "user-1"));
    }

    @Test
    void shouldUpdateUserSettingForNewAndExisting() {
        SettingRepositoryDomainRepository settingRepo = mock(SettingRepositoryDomainRepository.class);
        SettingValueRepositoryDomainRepository valueRepo = mock(SettingValueRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingValueAppServiceImpl service = new SettingValueAppServiceImpl(settingRepo, valueRepo, logger,
                new ObjectMapper());
        when(settingRepo.findByCode("site.title")).thenReturn(Optional.of(setting()));
        when(valueRepo.findUserValue("setting-1", "user-1")).thenReturn(Optional.empty());
        when(valueRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        TestIo.input("code", "site.title");
        TestIo.output("value", service.updateUserSetting("site.title", "{\"x\":2}", "user-1").getValueJson());
        assertEquals("{\"x\":2}", service.updateUserSetting("site.title", "{\"x\":2}", "user-1").getValueJson());

        SettingValueDomainAggregate existing = value("v-2", SettingScopeTypeDomainEnum.USER, "user-2", "{}");
        when(valueRepo.findUserValue("setting-1", "user-2")).thenReturn(Optional.of(existing));
        assertEquals("{\"y\":3}", service.updateUserSetting("site.title", "{\"y\":3}", "user-2").getValueJson());

        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> service.updateUserSetting("site.title", " ", "user-1"));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateUserSetting("site.title", "not-json", "user-1"));
    }

    @Test
    void shouldGetEffectiveSetting() {
        SettingRepositoryDomainRepository settingRepo = mock(SettingRepositoryDomainRepository.class);
        SettingValueRepositoryDomainRepository valueRepo = mock(SettingValueRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingValueAppServiceImpl service = new SettingValueAppServiceImpl(settingRepo, valueRepo, logger,
                new ObjectMapper());
        when(settingRepo.findByCode("site.title")).thenReturn(Optional.of(setting()));
        when(valueRepo.findSystemValue("setting-1"))
                .thenReturn(Optional.of(value("v-sys", SettingScopeTypeDomainEnum.SYSTEM, null, "{\"a\":1,\"b\":2}")));
        when(valueRepo.findUserValue("setting-1", "user-1"))
                .thenReturn(Optional.of(value("v-usr", SettingScopeTypeDomainEnum.USER, "user-1", "{\"b\":3}")));
        TestIo.input("code", "site.title");
        TestIo.output("systemOnly", service.getEffectiveSetting("site.title", null).getValueJson());
        assertEquals("{\"a\":1,\"b\":2}", service.getEffectiveSetting("site.title", null).getValueJson());
        EffectiveSettingAppDto merged = service.getEffectiveSetting("site.title", "user-1");
        assertTrue(merged.getValueJson().contains("\"a\":1"));
        assertTrue(merged.getValueJson().contains("\"b\":3"));
        when(settingRepo.findByCode("missing")).thenReturn(Optional.empty());
        TestIo.output("exception", SettingNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SettingNotFoundExceptionDomainException.class,
                () -> service.getEffectiveSetting("missing", "user-1"));
    }

    @Test
    void shouldFailMergeWhenStoredJsonInvalid() {
        SettingRepositoryDomainRepository settingRepo = mock(SettingRepositoryDomainRepository.class);
        SettingValueRepositoryDomainRepository valueRepo = mock(SettingValueRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingValueAppServiceImpl service = new SettingValueAppServiceImpl(settingRepo, valueRepo, logger,
                new ObjectMapper());
        when(settingRepo.findByCode("site.title")).thenReturn(Optional.of(setting()));
        when(valueRepo.findSystemValue("setting-1"))
                .thenReturn(Optional.of(value("v-sys", SettingScopeTypeDomainEnum.SYSTEM, null, "{")));
        when(valueRepo.findUserValue("setting-1", "user-1"))
                .thenReturn(Optional.of(value("v-usr", SettingScopeTypeDomainEnum.USER, "user-1", "{}")));
        TestIo.input("code", "site.title");
        TestIo.output("exception", IllegalStateException.class.getSimpleName());
        assertThrows(IllegalStateException.class, () -> service.getEffectiveSetting("site.title", "user-1"));
    }

    @Test
    void shouldGetEffectiveSettings() {
        SettingRepositoryDomainRepository settingRepo = mock(SettingRepositoryDomainRepository.class);
        SettingValueRepositoryDomainRepository valueRepo = mock(SettingValueRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingValueAppServiceImpl service = new SettingValueAppServiceImpl(settingRepo, valueRepo, logger,
                new ObjectMapper());
        when(settingRepo.findAll()).thenReturn(List.of(setting()));
        when(valueRepo.findSystemValue("setting-1"))
                .thenReturn(Optional.of(value("v-sys", SettingScopeTypeDomainEnum.SYSTEM, null, "{\"a\":1}")));
        TestIo.input("userId", (Object) null);
        TestIo.output("systemOnly", service.getEffectiveSettings(null).getSettings());
        assertEquals("{\"a\":1}", service.getEffectiveSettings(null).getSettings().get("site.title"));

        when(valueRepo.findAllByUserId("user-1"))
                .thenReturn(List.of(value("v-usr", SettingScopeTypeDomainEnum.USER, "user-1", "{\"b\":2}")));
        when(settingRepo.findById(new SettingIdDomainValueObj("setting-1"))).thenReturn(Optional.of(setting()));
        EffectiveSettingsAppDto merged = service.getEffectiveSettings("user-1");
        assertNotNull(merged.getSettings().get("site.title"));

        when(valueRepo.findAllByUserId("user-2"))
                .thenReturn(List.of(value("v-usr2", SettingScopeTypeDomainEnum.USER, "user-2", "{\"c\":3}")));
        when(settingRepo.findById(new SettingIdDomainValueObj("setting-1"))).thenReturn(Optional.empty());
        assertNotNull(service.getEffectiveSettings("user-2").getSettings());
    }

    @Test
    void shouldHandleBlankUserAndMergeEdgeCases() {
        SettingRepositoryDomainRepository settingRepo = mock(SettingRepositoryDomainRepository.class);
        SettingValueRepositoryDomainRepository valueRepo = mock(SettingValueRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingValueAppServiceImpl service = new SettingValueAppServiceImpl(settingRepo, valueRepo, logger,
                new ObjectMapper());
        when(settingRepo.findByCode("site.title")).thenReturn(Optional.of(setting()));
        when(valueRepo.findSystemValue("setting-1"))
                .thenReturn(Optional.of(value("v-sys", SettingScopeTypeDomainEnum.SYSTEM, null, "")));
        when(valueRepo.findUserValue("setting-1", "user-1"))
                .thenReturn(Optional.of(value("v-usr", SettingScopeTypeDomainEnum.USER, "user-1", "{\"a\":1}")));
        TestIo.input("userId", "blank");
        TestIo.output("blankUser", service.getEffectiveSetting("site.title", " ").getValueJson());
        assertNull(service.getEffectiveSetting("site.title", " ").getValueJson());
        assertEquals("{\"a\":1}", service.getEffectiveSetting("site.title", "user-1").getValueJson());

        when(settingRepo.findAll()).thenReturn(List.of(setting()));
        TestIo.output("blankUserAll", service.getEffectiveSettings(" ").getSettings());
        assertNotNull(service.getEffectiveSettings(" ").getSettings());

        when(valueRepo.findSystemValue("setting-1"))
                .thenReturn(Optional.of(value("v-sys2", SettingScopeTypeDomainEnum.SYSTEM, null, "1")));
        assertEquals("{\"a\":1}", service.getEffectiveSetting("site.title", "user-1").getValueJson());

        when(valueRepo.findUserValue("setting-1", "user-2"))
                .thenReturn(Optional.of(value("v-usr2", SettingScopeTypeDomainEnum.USER, "user-2", " ")));
        when(valueRepo.findSystemValue("setting-1"))
                .thenReturn(Optional.of(value("v-sys3", SettingScopeTypeDomainEnum.SYSTEM, null, "{\"b\":2}")));
        assertEquals("{\"b\":2}", service.getEffectiveSetting("site.title", "user-2").getValueJson());
    }

    @Test
    void shouldGetAndUpdateSystemSetting() {
        SettingRepositoryDomainRepository settingRepo = mock(SettingRepositoryDomainRepository.class);
        SettingValueRepositoryDomainRepository valueRepo = mock(SettingValueRepositoryDomainRepository.class);
        DomainLogger logger = mock(DomainLogger.class);
        SettingValueAppServiceImpl service = new SettingValueAppServiceImpl(settingRepo, valueRepo, logger,
                new ObjectMapper());
        when(settingRepo.findByCode("site.title")).thenReturn(Optional.of(setting()));
        when(valueRepo.findSystemValue("setting-1"))
                .thenReturn(Optional.of(value("v-sys", SettingScopeTypeDomainEnum.SYSTEM, null, "{\"a\":1}")));
        TestIo.input("code", "site.title");
        TestIo.output("systemValue", service.getSystemSetting("site.title").getValueJson());
        assertEquals("{\"a\":1}", service.getSystemSetting("site.title").getValueJson());

        when(valueRepo.findSystemValue("setting-2")).thenReturn(Optional.empty());
        SettingDomainAggregate setting2 = new SettingDomainAggregate(new SettingIdDomainValueObj("setting-2"),
                new SettingCodeDomainValueObj("site.name"), "站点名", "描述", SettingTypeDomainEnum.STRING,
                null, null, false, 2);
        when(settingRepo.findByCode("site.name")).thenReturn(Optional.of(setting2));
        when(valueRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        TestIo.input("newCode", "site.name");
        TestIo.output("newValue", service.updateSystemSetting("site.name", "{\"n\":1}", "admin").getValueJson());
        assertEquals("{\"n\":1}", service.updateSystemSetting("site.name", "{\"n\":1}", "admin").getValueJson());

        when(settingRepo.findByCode("missing")).thenReturn(Optional.empty());
        TestIo.output("exception", SettingNotFoundExceptionDomainException.class.getSimpleName());
        assertThrows(SettingNotFoundExceptionDomainException.class, () -> service.getSystemSetting("missing"));
        assertThrows(SettingNotFoundExceptionDomainException.class,
                () -> service.updateSystemSetting("missing", "{}", "admin"));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateSystemSetting("site.name", "invalid", "admin"));
    }

}
