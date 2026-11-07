package com.drizzlepal.domains.content.domain.model.valueobject;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

/** 内容公开分享链接。 */
public final class ContentShareDomainValueObj extends AbstractDomainValueObject {

    /**
     * 分享令牌
     */
    private final String token;

    /**
     * 内容标识
     */
    private final String contentId;

    /**
     * 过期时间，为 null 表示永不过期
     */
    private final LocalDateTime expiresAt;

    /**
     * 创建时间
     */
    private final LocalDateTime createdAt;

    /**
     * 构造内容分享链接。
     *
     * @param token
     *        分享令牌
     * @param contentId
     *        内容标识
     * @param expiresAt
     *        过期时间，为 null 表示永不过期
     * @param createdAt
     *        创建时间
     */
    public ContentShareDomainValueObj(String token, String contentId, LocalDateTime expiresAt,
            LocalDateTime createdAt) {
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
