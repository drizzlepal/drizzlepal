package com.drizzlepal.domains.content.infrastructure.controller.dto;

import com.drizzlepal.domains.common.infrastructure.controller.dto.InfrastructureResponse;

import java.time.LocalDateTime;

/** 内容分享链接响应。 */
public class ShareResponse implements InfrastructureResponse {

    private final String token;
    private final String contentId;
    private final LocalDateTime expiresAt;
    private final String shareUrl;

    public ShareResponse(String token, String contentId, LocalDateTime expiresAt, String shareUrl) {
        this.token = token;
        this.contentId = contentId;
        this.expiresAt = expiresAt;
        this.shareUrl = shareUrl;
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

    public String getShareUrl() {
        return shareUrl;
    }

}
