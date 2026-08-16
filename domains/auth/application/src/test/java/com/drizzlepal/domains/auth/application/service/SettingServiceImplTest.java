package com.drizzlepal.domains.auth.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.service.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingEntry;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.repository.SettingEntryRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.fasterxml.jackson.databind.ObjectMapper;

class SettingServiceImplTest {

    private SettingEntryRepository repository;

    private SettingServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(SettingEntryRepository.class);
        service = new SettingServiceImpl(repository, mock(DomainLogger.class), new ObjectMapper());
    }

    @Test
    void getCurrentUserSettingReturnsEmptyOverrideWhenMissing() {
        when(repository.findByUserId(any(), any())).thenReturn(Optional.empty());

        var result = service.getCurrentUserSetting("ui.appearance", "user-1");

        TestIo.input("key", "ui.appearance");
        TestIo.output("scopeType", result.getScopeType());
        TestIo.output("valueJson", result.getValueJson());
        assertEquals("USER", result.getScopeType());
        assertEquals("user-1", result.getScopeId());
        assertEquals(null, result.getValueJson());
    }

    @Test
    void updateCurrentUserSettingSavesUserScope() {
        SettingEntry saved = new SettingEntry("ui.appearance", SettingScopeType.USER, "user-1",
                "{\"themeMode\":\"dark\"}");
        when(repository.save(any())).thenReturn(saved);

        var result = service.updateCurrentUserSetting(
                new UpdateSettingCommand("ui.appearance", "{\"themeMode\":\"dark\"}"), "user-1");

        TestIo.input("userId", "user-1");
        TestIo.output("key", result.getKey());
        TestIo.output("valueJson", result.getValueJson());
        assertEquals("ui.appearance", result.getKey());
        assertEquals("{\"themeMode\":\"dark\"}", result.getValueJson());
        verify(repository).save(any());
    }

    @Test
    void getEffectiveSettingMergesUserOverrideOnSystemDefault() {
        when(repository.findSystem("ui.appearance")).thenReturn(Optional.of(new SettingEntry("ui.appearance",
                SettingScopeType.SYSTEM, null, "{\"themeMode\":\"dark\",\"title\":\"Drizzlepal\"}")));
        when(repository.findByUserId(any(), any())).thenReturn(Optional
                .of(new SettingEntry("ui.appearance", SettingScopeType.USER, "user-1", "{\"title\":\"Mine\"}")));

        var result = service.getEffectiveSetting("ui.appearance", "user-1");

        TestIo.input("key", "ui.appearance");
        TestIo.output("valueJson", result.getValueJson());
        assertEquals("ui.appearance", result.getKey());
        assertEquals("{\"themeMode\":\"dark\",\"title\":\"Mine\"}", result.getValueJson());
    }

    @Test
    void getEffectiveSettingsReturnsMergedMap() {
        when(repository.findAllSystem()).thenReturn(List.of(
                new SettingEntry("ui.appearance", SettingScopeType.SYSTEM, null,
                        "{\"themeMode\":\"dark\",\"title\":\"Drizzlepal\"}"),
                new SettingEntry("integration.openai", SettingScopeType.SYSTEM, null,
                        "{\"baseUrl\":\"https://api.openai.com\"}")));
        when(repository.findAllByUserId(any())).thenReturn(
                List.of(new SettingEntry("ui.appearance", SettingScopeType.USER, "user-1", "{\"title\":\"Mine\"}")));

        var result = service.getEffectiveSettings("user-1");

        TestIo.input("userId", "user-1");
        TestIo.output("keys", result.getSettings().keySet());
        TestIo.output("uiAppearance", result.getSettings().get("ui.appearance"));
        assertEquals(2, result.getSettings().size());
        assertEquals("{\"themeMode\":\"dark\",\"title\":\"Mine\"}", result.getSettings().get("ui.appearance"));
        assertEquals("{\"baseUrl\":\"https://api.openai.com\"}", result.getSettings().get("integration.openai"));
    }

}
