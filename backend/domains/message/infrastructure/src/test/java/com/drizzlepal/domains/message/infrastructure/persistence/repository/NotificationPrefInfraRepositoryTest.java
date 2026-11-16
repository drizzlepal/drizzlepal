package com.drizzlepal.domains.message.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
import com.drizzlepal.domains.message.domain.model.valueobject.NotificationPrefDomainValueObj;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.NotificationPrefInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.mapper.NotificationPrefInfraMapper;

/**
 * {@link NotificationPrefInfraRepository} 单元测试：按用户查询、按用户+类型查询、新增/更新保存分支。
 */
class NotificationPrefInfraRepositoryTest {

    private static final String USER_ID = "user-1";
    private static final String TYPE = "system";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private NotificationPrefInfraMapper mapper;
    private NotificationPrefInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(NotificationPrefInfraMapper.class);
        repository = new NotificationPrefInfraRepository(mapper);
    }

    @Test
    void findByUserId_shouldMapDataObjects() {
        when(mapper.selectList(any())).thenReturn(List.of(dataObject("pref-1", true), dataObject("pref-2", false)));

        TestIo.input("userId", USER_ID);
        List<NotificationPrefDomainValueObj> result = repository.findByUserId(USER_ID);

        TestIo.output("size", result.size());
        assertEquals(2, result.size());
        assertEquals("pref-1", result.get(0).getId());
        assertTrue(result.get(0).getEnabled());
    }

    @Test
    void findByUserIdAndType_hit_shouldReturnOptional() {
        when(mapper.selectOne(any())).thenReturn(dataObject("pref-1", true));

        TestIo.input("prefType", TYPE);
        Optional<NotificationPrefDomainValueObj> result = repository.findByUserIdAndType(USER_ID, TYPE);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(TYPE, result.get().getPrefType());
    }

    @Test
    void findByUserIdAndType_miss_shouldReturnEmpty() {
        when(mapper.selectOne(any())).thenReturn(null);

        TestIo.input("prefType", TYPE);
        Optional<NotificationPrefDomainValueObj> result = repository.findByUserIdAndType(USER_ID, TYPE);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isEmpty());
    }

    @Test
    void saveOrUpdate_new_shouldInsert() {
        when(mapper.selectById("pref-new")).thenReturn(null);

        TestIo.input("id", "pref-new");
        repository.saveOrUpdate(new NotificationPrefDomainValueObj("pref-new", USER_ID, TYPE, true));

        TestIo.output("inserted", true);
        verify(mapper).insert(any(NotificationPrefInfraDataObj.class));
        verify(mapper, never()).updateById(any(NotificationPrefInfraDataObj.class));
    }

    @Test
    void saveOrUpdate_existing_shouldUpdate() {
        NotificationPrefInfraDataObj existed = dataObject("pref-1", true);
        existed.setCreatedAt(NOW.minusDays(1));
        when(mapper.selectById("pref-1")).thenReturn(existed);

        TestIo.input("id", "pref-1");
        repository.saveOrUpdate(new NotificationPrefDomainValueObj("pref-1", USER_ID, TYPE, false));

        TestIo.output("updated", true);
        verify(mapper).updateById(any(NotificationPrefInfraDataObj.class));
    }

    @Test
    void dataObject_roundTrip_shouldPersistFields() {
        NotificationPrefInfraDataObj dataObject = new NotificationPrefInfraDataObj();
        dataObject.setUserId(USER_ID);
        dataObject.setPrefType(TYPE);
        dataObject.setEnabled(true);

        TestIo.input("userId", dataObject.getUserId());
        assertEquals(USER_ID, dataObject.getUserId());
        assertEquals(TYPE, dataObject.getPrefType());
        assertTrue(dataObject.getEnabled());
    }

    private NotificationPrefInfraDataObj dataObject(String id, boolean enabled) {
        NotificationPrefInfraDataObj dataObject = new NotificationPrefInfraDataObj();
        dataObject.setId(id);
        dataObject.setUserId(USER_ID);
        dataObject.setPrefType(TYPE);
        dataObject.setEnabled(enabled);
        dataObject.setDeleted(false);
        dataObject.setCreatedAt(NOW);
        dataObject.setUpdatedAt(NOW);
        return dataObject;
    }
}