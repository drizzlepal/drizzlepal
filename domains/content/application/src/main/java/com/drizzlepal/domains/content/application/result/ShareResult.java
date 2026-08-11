package com.drizzlepal.domains.content.application.result;

import java.time.LocalDateTime;

/** 内容公开分享结果。 */
public class ShareResult {

    private final String token;
    private final String contentId;
    private final LocalDateTime expiresAt;
    private final String shareUrl;

    public ShareResult(String token, String contentId, LocalDateTime expiresAt, String shareUrl) {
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
