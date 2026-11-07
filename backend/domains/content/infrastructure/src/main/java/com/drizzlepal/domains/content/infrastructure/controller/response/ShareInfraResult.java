package com.drizzlepal.domains.content.infrastructure.controller.response;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

/** 内容分享链接响应。 */
public class ShareInfraResult implements InfrastructureResponse {

    /** 分享令牌。 */
    private final String token;
    /** 内容 ID。 */
    private final String contentId;
    /** 过期时间。 */
    private final LocalDateTime expiresAt;
    /** 分享访问地址。 */
    private final String shareUrl;

    /**
     * 构造 ShareInfraResult。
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
    public ShareInfraResult(String token, String contentId, LocalDateTime expiresAt, String shareUrl) {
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
