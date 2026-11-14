package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class BackupObjectEntryDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldConstructAndReturnGetters() {
        BackupObjectEntryDomainValueObj entry = new BackupObjectEntryDomainValueObj("drizzlepal", "avatar/1.png",
                "image/png", 2048L);
        TestIo.input("objectKey", "avatar/1.png");
        TestIo.output("size", entry.getSize());
        assertEquals("drizzlepal", entry.getBucket());
        assertEquals("avatar/1.png", entry.getObjectKey());
        assertEquals("image/png", entry.getContentType());
        assertEquals(2048L, entry.getSize());
    }

    @Test
    void shouldThrowWhenBucketIsNullOrBlank() {
        TestIo.input("bucket", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new BackupObjectEntryDomainValueObj(null, "key", "t", 1));
        TestIo.input("bucket", " ");
        TestIo.output("exceptionBlank", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new BackupObjectEntryDomainValueObj(" ", "key", "t", 1));
    }

    @Test
    void shouldThrowWhenObjectKeyIsNullOrBlank() {
        TestIo.input("objectKey", (Object) null);
        TestIo.output("exceptionNull", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new BackupObjectEntryDomainValueObj("b", null, "t", 1));
        TestIo.input("objectKey", "");
        TestIo.output("exceptionEmpty", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new BackupObjectEntryDomainValueObj("b", "", "t", 1));
    }

    @Test
    void shouldThrowWhenSizeIsNegative() {
        TestIo.input("size", -1L);
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class, () -> new BackupObjectEntryDomainValueObj("b", "key", "t", -1));
    }

    @Test
    void shouldSupportEqualsHashCodeAndToString() {
        BackupObjectEntryDomainValueObj entry = new BackupObjectEntryDomainValueObj("b", "key", "t", 1);
        BackupObjectEntryDomainValueObj same = new BackupObjectEntryDomainValueObj("b", "key", "t", 1);
        BackupObjectEntryDomainValueObj diffSize = new BackupObjectEntryDomainValueObj("b", "key", "t", 2);
        BackupObjectEntryDomainValueObj diffBucket = new BackupObjectEntryDomainValueObj("c", "key", "t", 1);
        BackupObjectEntryDomainValueObj diffKey = new BackupObjectEntryDomainValueObj("b", "other", "t", 1);
        BackupObjectEntryDomainValueObj diffType = new BackupObjectEntryDomainValueObj("b", "key", "u", 1);
        TestIo.input("entry", entry.toString());
        TestIo.output("equalsSame", entry.equals(same));
        assertEquals(entry, same);
        assertEquals(entry.hashCode(), same.hashCode());
        assertNotEquals(entry, diffSize);
        assertNotEquals(entry, diffBucket);
        assertNotEquals(entry, diffKey);
        assertNotEquals(entry, diffType);
        assertTrue(entry.equals(entry));
        assertFalse(entry.equals(null));
        assertFalse(entry.equals("x"));
        assertNotNull(entry.toString());
    }

}
