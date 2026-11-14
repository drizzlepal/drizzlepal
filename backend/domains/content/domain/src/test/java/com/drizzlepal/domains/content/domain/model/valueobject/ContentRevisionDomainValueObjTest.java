package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 内容修订版本快照值对象测试：覆盖构造取值。
 */
class ContentRevisionDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldReturnAllFields() {
        LocalDateTime createdAt = LocalDateTime.now();
        ContentRevisionDomainValueObj revision = new ContentRevisionDomainValueObj("rev-1", "content-1", 3, "标题",
                "摘要", "正文", "变更说明", "user-1", createdAt);
        TestIo.input("id", "rev-1");
        TestIo.input("revNo", 3);
        TestIo.output("revNo", revision.getRevNo());
        TestIo.output("title", revision.getTitle());
        TestIo.output("changeNote", revision.getChangeNote());
        TestIo.output("updatedBy", revision.getUpdatedBy());
        assertEquals("rev-1", revision.getId());
        assertEquals("content-1", revision.getContentId());
        assertEquals(3, revision.getRevNo());
        assertEquals("标题", revision.getTitle());
        assertEquals("摘要", revision.getSummary());
        assertEquals("正文", revision.getBody());
        assertEquals("变更说明", revision.getChangeNote());
        assertEquals("user-1", revision.getUpdatedBy());
        assertEquals(createdAt, revision.getCreatedAt());
    }

    @Test
    void shouldAllowNullOptionalFields() {
        ContentRevisionDomainValueObj revision = new ContentRevisionDomainValueObj("rev-2", "content-1", 1, null, null,
                null, null, null, null);
        TestIo.input("id", "rev-2");
        TestIo.output("title", String.valueOf(revision.getTitle()));
        TestIo.output("body", String.valueOf(revision.getBody()));
        assertNull(revision.getTitle());
        assertNull(revision.getSummary());
        assertNull(revision.getBody());
        assertNull(revision.getChangeNote());
        assertNull(revision.getUpdatedBy());
        assertNull(revision.getCreatedAt());
    }

}
