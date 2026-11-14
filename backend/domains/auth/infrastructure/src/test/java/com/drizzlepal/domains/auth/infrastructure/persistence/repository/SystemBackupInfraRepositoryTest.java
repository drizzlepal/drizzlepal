package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.aggregate.SystemBackupDomainAggregate;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SystemBackupInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.SystemBackupInfraMapper;

/**
 * {@link SystemBackupInfraRepository} 单元测试（Mockito，不依赖数据库）：保存/查询/最近备份/删除的
 * 正常与空结果分支。
 */
class SystemBackupInfraRepositoryTest {

    private static final String ID = "backup-1";
    private static final String OBJECT_KEY = "backups/2026-08-12/backup.zip";

    private SystemBackupInfraMapper mapper;
    private TokenContextProvider tokenContextProvider;
    private SystemBackupInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(SystemBackupInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        repository = new SystemBackupInfraRepository(mapper, tokenContextProvider);
    }

    @Test
    void save_new_inserts() {
        SystemBackupDomainAggregate backup = new SystemBackupDomainAggregate(
                ID, OBJECT_KEY, "backup.zip", 1024L, 5, 1000L, 10, 5120L);
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("backupId", ID);
        repository.save(backup);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(SystemBackupInfraDataObj.class));
        verify(mapper, never()).updateById(any(SystemBackupInfraDataObj.class));
    }

    @Test
    void findById_found() {
        SystemBackupInfraDataObj doObj = new SystemBackupInfraDataObj();
        doObj.setId(ID);
        doObj.setObjectKey(OBJECT_KEY);
        doObj.setFileName("backup.zip");
        doObj.setFileSize(1024L);
        doObj.setTableCount(5);
        doObj.setRowCount(1000L);
        doObj.setObjectCount(10);
        doObj.setObjectBytes(5120L);
        doObj.setDeleted(false);
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        Optional<SystemBackupDomainAggregate> result = repository.findById(ID);

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        assertEquals(OBJECT_KEY, result.get().getObjectKey());
    }

    @Test
    void findById_notFound() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.findById("missing").isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findRecent_returnsList() {
        SystemBackupInfraDataObj doObj = new SystemBackupInfraDataObj();
        doObj.setId(ID);
        doObj.setObjectKey(OBJECT_KEY);
        doObj.setFileName("backup.zip");
        doObj.setDeleted(false);
        Page<SystemBackupInfraDataObj> page = new Page<>(1, 5);
        page.setRecords(List.of(doObj));
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

        TestIo.input("limit", 5);
        List<SystemBackupDomainAggregate> result = repository.findRecent(5);

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void deleteById_found_softDeletes() {
        SystemBackupInfraDataObj doObj = new SystemBackupInfraDataObj();
        doObj.setId(ID);
        doObj.setObjectKey(OBJECT_KEY);
        doObj.setFileName("backup.zip");
        doObj.setDeleted(false);
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        TestIo.input("operatorId", "admin");
        repository.deleteById(ID, "admin");

        TestIo.output("softDeleted", true);
        verify(mapper).updateById(any(SystemBackupInfraDataObj.class));
    }

    @Test
    void deleteById_notFound_noOp() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        TestIo.input("operatorId", "admin");
        repository.deleteById("missing", "admin");

        TestIo.output("softDeleted", false);
        verify(mapper, never()).updateById(any(SystemBackupInfraDataObj.class));
    }
}
