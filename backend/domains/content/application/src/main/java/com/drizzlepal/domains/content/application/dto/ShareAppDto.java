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

    /** 获取分享令牌。 */
    public String getToken() {
        return token;
    }

    /** 获取内容ID。 */
    public String getContentId() {
        return contentId;
    }

    /** 获取过期时间。 */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /** 获取分享链接。 */
    public String getShareUrl() {
        return shareUrl;
    }

}
