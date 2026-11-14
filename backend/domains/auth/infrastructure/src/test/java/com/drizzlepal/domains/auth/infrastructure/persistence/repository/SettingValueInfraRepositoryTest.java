package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.aggregate.SettingValueDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.SettingScopeTypeDomainEnum;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingValueInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SettingValueInfraMapper;

/**
 * {@link SettingValueInfraRepository} 单元测试（Mockito，不依赖数据库）：保存/查询/删除设置值的
 * 正常与空结果分支。
 */
class SettingValueInfraRepositoryTest {

    private static final String ID = "sv-1";
    private static final String SETTING_ID = "setting-1";
    private static final String SCOPE_ID = "user-1";
    private static final String VALUE = "{\"theme\":\"dark\"}";

    private SettingValueInfraMapper mapper;
    private SettingValueInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(SettingValueInfraMapper.class);
        repository = new SettingValueInfraRepository(mapper);
    }

    @Test
    void save_new_inserts() {
        SettingValueDomainAggregate settingValue = new SettingValueDomainAggregate(
                ID, SETTING_ID, SettingScopeTypeDomainEnum.SYSTEM, null, VALUE);
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("settingId", SETTING_ID);
        TestIo.input("scopeType", "SYSTEM");
        repository.save(settingValue);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(SettingValueInfraDataObj.class));
        verify(mapper, never()).updateById(any(SettingValueInfraDataObj.class));
    }

    @Test
    void save_existing_updates() {
        SettingValueDomainAggregate settingValue = new SettingValueDomainAggregate(
                ID, SETTING_ID, SettingScopeTypeDomainEnum.SYSTEM, null, VALUE);
        SettingValueInfraDataObj existed = new SettingValueInfraDataObj();
        existed.setId(ID);
        when(mapper.selectById(ID)).thenReturn(existed);

        TestIo.input("settingId", SETTING_ID);
        TestIo.input("scopeType", "SYSTEM");
        repository.save(settingValue);

        TestIo.output("updated", true);
        verify(mapper).updateById(any(SettingValueInfraDataObj.class));
        verify(mapper, never()).insert(any(SettingValueInfraDataObj.class));
    }

    @Test
    void findBySettingIdAndScope_found() {
        SettingValueInfraDataObj doObj = new SettingValueInfraDataObj();
        doObj.setId(ID);
        doObj.setSettingId(SETTING_ID);
        doObj.setScopeType(SettingScopeTypeDomainEnum.SYSTEM.name());
        doObj.setScopeId(null);
        doObj.setValue(VALUE);
        when(mapper.selectBySettingIdAndScope(SETTING_ID, "SYSTEM", null)).thenReturn(doObj);

        TestIo.input("settingId", SETTING_ID);
        TestIo.input("scopeType", "SYSTEM");
        TestIo.input("scopeId", "null");
        Optional<SettingValueDomainAggregate> result =
                repository.findBySettingIdAndScope(SETTING_ID, SettingScopeTypeDomainEnum.SYSTEM, null);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        assertEquals(VALUE, result.get().getValue());
    }

    @Test
    void findBySettingIdAndScope_notFound() {
        when(mapper.selectBySettingIdAndScope(SETTING_ID, "SYSTEM", null)).thenReturn(null);

        TestIo.input("settingId", SETTING_ID);
        TestIo.input("scopeType", "SYSTEM");
        TestIo.input("scopeId", "null");
        assertFalse(repository.findBySettingIdAndScope(SETTING_ID, SettingScopeTypeDomainEnum.SYSTEM, null)
                .isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findSystemValue_found() {
        SettingValueInfraDataObj doObj = new SettingValueInfraDataObj();
        doObj.setId(ID);
        doObj.setSettingId(SETTING_ID);
        doObj.setScopeType(SettingScopeTypeDomainEnum.SYSTEM.name());
        doObj.setValue(VALUE);
        when(mapper.selectSystemValue(SETTING_ID)).thenReturn(doObj);

        TestIo.input("settingId", SETTING_ID);
        Optional<SettingValueDomainAggregate> result = repository.findSystemValue(SETTING_ID);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(VALUE, result.get().getValue());
    }

    @Test
    void findSystemValue_notFound() {
        when(mapper.selectSystemValue(SETTING_ID)).thenReturn(null);

        TestIo.input("settingId", "missing");
        assertFalse(repository.findSystemValue("missing").isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findUserValue_found() {
        SettingValueInfraDataObj doObj = new SettingValueInfraDataObj();
        doObj.setId(ID);
        doObj.setSettingId(SETTING_ID);
        doObj.setScopeType(SettingScopeTypeDomainEnum.USER.name());
        doObj.setScopeId(SCOPE_ID);
        doObj.setValue(VALUE);
        when(mapper.selectUserValue(SETTING_ID, SCOPE_ID)).thenReturn(doObj);

        TestIo.input("settingId", SETTING_ID);
        TestIo.input("userId", SCOPE_ID);
        Optional<SettingValueDomainAggregate> result = repository.findUserValue(SETTING_ID, SCOPE_ID);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(SCOPE_ID, result.get().getScopeId());
    }

    @Test
    void findUserValue_notFound() {
        when(mapper.selectUserValue(SETTING_ID, SCOPE_ID)).thenReturn(null);

        TestIo.input("settingId", SETTING_ID);
        TestIo.input("userId", SCOPE_ID);
        assertFalse(repository.findUserValue(SETTING_ID, SCOPE_ID).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findAllSystemValues_returnsList() {
        SettingValueInfraDataObj doObj = new SettingValueInfraDataObj();
        doObj.setId(ID);
        doObj.setSettingId(SETTING_ID);
        doObj.setScopeType(SettingScopeTypeDomainEnum.SYSTEM.name());
        doObj.setScopeId(null);
        doObj.setValue(VALUE);
        when(mapper.selectAllSystemValues()).thenReturn(List.of(doObj));

        TestIo.input("invoked", true);
        List<SettingValueDomainAggregate> result = repository.findAllSystemValues();

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        assertEquals(VALUE, result.get(0).getValue());
    }

    @Test
    void findAllByUserId_returnsList() {
        SettingValueInfraDataObj doObj = new SettingValueInfraDataObj();
        doObj.setId(ID);
        doObj.setSettingId(SETTING_ID);
        doObj.setScopeType(SettingScopeTypeDomainEnum.USER.name());
        doObj.setScopeId(SCOPE_ID);
        doObj.setValue(VALUE);
        when(mapper.selectAllByUserId(SCOPE_ID)).thenReturn(List.of(doObj));

        TestIo.input("userId", SCOPE_ID);
        List<SettingValueDomainAggregate> result = repository.findAllByUserId(SCOPE_ID);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void deleteById_found_updates() {
        SettingValueInfraDataObj doObj = new SettingValueInfraDataObj();
        doObj.setId(ID);
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        TestIo.input("operatorId", "admin");
        repository.deleteById(ID, "admin");

        TestIo.output("updated", true);
        verify(mapper).updateById(any(SettingValueInfraDataObj.class));
    }

    @Test
    void deleteById_notFound_noOp() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        TestIo.input("operatorId", "admin");
        repository.deleteById("missing", "admin");

        TestIo.output("updated", false);
        verify(mapper, never()).updateById(any(SettingValueInfraDataObj.class));
    }
}
