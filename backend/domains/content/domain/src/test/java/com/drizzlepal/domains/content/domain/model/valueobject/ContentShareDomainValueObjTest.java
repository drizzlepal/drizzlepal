package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 内容公开分享链接值对象测试：覆盖构造取值与过期判定分支。
 */
class ContentShareDomainValueObjTest implements DomainValueObject {

    @Test
    void shouldReturnAllFields() {
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(1);
        LocalDateTime createdAt = LocalDateTime.now().minusDays(1);
        ContentShareDomainValueObj share = new ContentShareDomainValueObj("token-1", "content-1", expiresAt, createdAt);
        TestIo.input("token", "token-1");
        TestIo.input("contentId", "content-1");
        TestIo.output("token", share.getToken());
        TestIo.output("contentId", share.getContentId());
        TestIo.output("expiresAt", String.valueOf(share.getExpiresAt()));
        TestIo.output("createdAt", String.valueOf(share.getCreatedAt()));
        assertEquals("token-1", share.getToken());
        assertEquals("content-1", share.getContentId());
        assertEquals(expiresAt, share.getExpiresAt());
        assertEquals(createdAt, share.getCreatedAt());
    }

    @Test
    void shouldNotBeExpiredWhenExpiresAtIsNull() {
        ContentShareDomainValueObj share = new ContentShareDomainValueObj("token-2", "content-1", null,
                LocalDateTime.now());
        TestIo.input("expiresAt", (Object) null);
        TestIo.output("expired", share.isExpired());
        assertFalse(share.isExpired());
    }

    @Test
    void shouldBeExpiredWhenExpiresAtIsPast() {
        LocalDateTime expiresAt = LocalDateTime.now().minusMinutes(1);
        ContentShareDomainValueObj share = new ContentShareDomainValueObj("token-3", "content-1", expiresAt,
                LocalDateTime.now().minusDays(2));
        TestIo.input("expiresAt", String.valueOf(expiresAt));
        TestIo.output("expired", share.isExpired());
        assertTrue(share.isExpired());
    }

    @Test
    void shouldNotBeExpiredWhenExpiresAtIsFuture() {
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(5);
        ContentShareDomainValueObj share = new ContentShareDomainValueObj("token-4", "content-1", expiresAt,
                LocalDateTime.now());
        TestIo.input("expiresAt", String.valueOf(expiresAt));
        TestIo.output("expired", share.isExpired());
        assertFalse(share.isExpired());
    }

}
