package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容公开分享链接。 */
public final class ContentShare extends AbstractDomainValueObject {

    private final String token;

    private final String contentId;

    private final LocalDateTime expiresAt;

    private final LocalDateTime createdAt;

    public ContentShare(String token, String contentId, LocalDateTime expiresAt, LocalDateTime createdAt) {
        this.token = token;
        this.contentId = contentId;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }

    public String getToken() {
        return token;
    }

    public String getContentId() {
        return contentId;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 分享是否已过期（无过期时间视为永不过期）。 */
    public boolean isExpired() {
        return expiresAt != null && expiresAt.isBefore(LocalDateTime.now());
    }

}
