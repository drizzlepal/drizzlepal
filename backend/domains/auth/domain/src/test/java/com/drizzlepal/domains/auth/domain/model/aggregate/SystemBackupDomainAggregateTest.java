package com.drizzlepal.domains.auth.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class SystemBackupDomainAggregateTest implements DomainAggregate {

    @Test
    void shouldConstructAndReturnGetters() {
        SystemBackupDomainAggregate backup = new SystemBackupDomainAggregate("backup-1",
                "backup/2026/auth-20260101.zip", "auth-20260101.zip", 1024L, 5, 100L, 3, 2048L);
        TestIo.input("id", "backup-1");
        TestIo.output("fileSize", backup.getFileSize());
        assertEquals("backup-1", backup.getId());
        assertEquals("backup/2026/auth-20260101.zip", backup.getObjectKey());
        assertEquals("auth-20260101.zip", backup.getFileName());
        assertEquals(1024L, backup.getFileSize());
        assertEquals(5, backup.getTableCount());
        assertEquals(100L, backup.getRowCount());
        assertEquals(3, backup.getObjectCount());
        assertEquals(2048L, backup.getObjectBytes());
    }

    @Test
    void shouldThrowWhenTextFieldsAreNullOrBlank() {
        TestIo.input("id", (Object) null);
        TestIo.output("exceptionId", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SystemBackupDomainAggregate(null, "key", "name",
                1, 1, 1, 1, 1));
        TestIo.input("objectKey", " ");
        TestIo.output("exceptionObjectKey", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SystemBackupDomainAggregate("id", " ", "name",
                1, 1, 1, 1, 1));
        TestIo.input("fileName", (Object) null);
        TestIo.output("exceptionFileName", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SystemBackupDomainAggregate("id", "key", null,
                1, 1, 1, 1, 1));
    }

    @Test
    void shouldThrowWhenNumericFieldsAreNegative() {
        TestIo.input("fileSize", -1L);
        TestIo.output("exceptionFileSize", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SystemBackupDomainAggregate("id", "key", "name",
                -1, 1, 1, 1, 1));
        TestIo.input("tableCount", -1);
        TestIo.output("exceptionTableCount", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SystemBackupDomainAggregate("id", "key", "name",
                1, -1, 1, 1, 1));
        TestIo.input("rowCount", -1L);
        TestIo.output("exceptionRowCount", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SystemBackupDomainAggregate("id", "key", "name",
                1, 1, -1, 1, 1));
        TestIo.input("objectCount", -1);
        TestIo.output("exceptionObjectCount", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SystemBackupDomainAggregate("id", "key", "name",
                1, 1, 1, -1, 1));
        TestIo.input("objectBytes", -1L);
        TestIo.output("exceptionObjectBytes", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new SystemBackupDomainAggregate("id", "key", "name",
                1, 1, 1, 1, -1));
    }

}
