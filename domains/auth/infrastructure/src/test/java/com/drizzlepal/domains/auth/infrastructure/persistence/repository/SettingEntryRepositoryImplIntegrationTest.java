package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenContext;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingEntry;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeType;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserId;
import com.drizzlepal.domains.auth.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingEntryDO;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingEntryMapper;

class SettingEntryRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SettingEntryRepositoryImpl repository;

    @Autowired
    private SettingEntryMapper settingEntryMapper;

    @BeforeEach
    void setUp() {
        settingEntryMapper.deleteById("setting:system:ui.appearance");
        settingEntryMapper.deleteById("setting:user:test-user-1:ui.appearance");
    }

    @Test
    void saveSystemAndFindShouldPersistJsonValue() {
        SettingEntry settings = new SettingEntry("ui.appearance", SettingScopeType.SYSTEM, null,
                "{\"themeMode\":\"dark\"}");
        repository.save(settings);

        SettingEntry found = repository.findSystem("ui.appearance").orElseThrow();
        SettingEntryDO entry = settingEntryMapper.selectById("setting:system:ui.appearance");

        TestIo.output("value", entry.getValue());
        TestIo.output("valueJson", found.getValueJson());
        assertEquals("{\"themeMode\":\"dark\"}", found.getValueJson());
        assertNotNull(entry.getValue());
    }

    @Test
    void saveUserShouldPersistAuditFields() {
        LocalDateTime now = LocalDateTime.now();
        AccessToken operator = new AccessToken("test-user-1", "session-1", "tester", now, now.plusHours(1));
        TokenContext.withToken(operator, () -> {
            SettingEntry settings = new SettingEntry("ui.appearance", SettingScopeType.USER, "test-user-1",
                    "{\"themeMode\":\"dark\"}");
            repository.save(settings);

            SettingEntry found = repository.findByUserId("ui.appearance", new UserId("test-user-1")).orElseThrow();

            TestIo.input("userId", "test-user-1");
            TestIo.output("createdBy", found.getCreatedBy());
            TestIo.output("valueJson", found.getValueJson());
            assertEquals("test-user-1", found.getCreatedBy());
            assertEquals("{\"themeMode\":\"dark\"}", found.getValueJson());
            return null;
        });
    }

}
