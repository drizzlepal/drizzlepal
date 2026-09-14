package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

import java.time.LocalDateTime;

/** 内容分享链接响应。 */
public class ShareResponse implements InfrastructureResponse {

    private final String token;
    private final String contentId;
    private final LocalDateTime expiresAt;
    private final String shareUrl;

    /**
     * 构造 ShareResponse。
     *
     * @param token
     *        分享令牌
     * @param contentId
     *        内容 ID
     * @param expiresAt
     *        过期时间
     * @param shareUrl
     *        分享访问地址
     */
    public ShareResponse(String token, String contentId, LocalDateTime expiresAt, String shareUrl) {
        this.token = token;
        this.contentId = contentId;
        this.expiresAt = expiresAt;
        this.shareUrl = shareUrl;
    }

    /**
     * 获取分享令牌。
     *
     * @return 分享令牌
     */
    public String getToken() {
        return token;
    }

    /**
     * 获取内容 ID。
     *
     * @return 内容 ID
     */
    public String getContentId() {
        return contentId;
    }

    /**
     * 获取过期时间。
     *
     * @return 过期时间
     */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /**
     * 获取分享访问地址。
     *
     * @return 分享访问地址
     */
    public String getShareUrl() {
        return shareUrl;
    }

}
