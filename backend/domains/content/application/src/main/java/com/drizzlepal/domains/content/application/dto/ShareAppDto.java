package com.drizzlepal.domains.content.application.dto;

import java.time.LocalDateTime;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 内容公开分享结果。 */
public class ShareAppDto implements ApplicationDto {

    /** 分享令牌。 */
    private final String token;
    /** 内容ID。 */
    private final String contentId;
    /** 过期时间。 */
    private final LocalDateTime expiresAt;
    /** 分享链接。 */
    private final String shareUrl;

    /**
     * 构造内容公开分享结果。
     *
     * @param token
     *        分享令牌
     * @param contentId
     *        内容ID
     * @param expiresAt
     *        过期时间
     * @param shareUrl
     *        分享链接
     */
    public ShareAppDto(String token, String contentId, LocalDateTime expiresAt, String shareUrl) {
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
