package com.drizzlepal.domains.content.infrastructure.persistence.dataobject;

import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("content.content_share")
public class ContentShareInfraDataObj implements InfrastructureDataObject {

    /** 分享令牌。 */
    @TableId(value = "token", type = IdType.INPUT)
    private String token;

    /** 所属内容 ID。 */
    private String contentId;

    /** 过期时间。 */
    private LocalDateTime expiresAt;

    /** 创建时间。 */
    private LocalDateTime createdAt;

    /** 获取分享令牌。 */
    public String getToken() {
        return token;
    }

    /** 设置分享令牌。 */
    public void setToken(String token) {
        this.token = token;
    }

    /** 获取所属内容 ID。 */
    public String getContentId() {
        return contentId;
    }

    /** 设置所属内容 ID。 */
    public void setContentId(String contentId) {
        this.contentId = contentId;
    }

    /** 获取过期时间。 */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    /** 设置过期时间。 */
    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    /** 获取创建时间。 */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

}
