package com.drizzlepal.domains.message.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 用户通知偏好。 */
public class NotificationPrefAppDto implements ApplicationDto {

    /**
     * 用户 ID
     */
    private final String userId;

    /**
     * 偏好类型（system/notice/mention/like/comment_reply）
     */
    private final String prefType;

    /**
     * 是否启用
     */
    private final Boolean enabled;

    /**
     * 构造用户通知偏好。
     *
     * @param userId   用户 ID
     * @param prefType 偏好类型
     * @param enabled  是否启用
     */
    public NotificationPrefAppDto(String userId, String prefType, Boolean enabled) {
        this.userId = userId;
        this.prefType = prefType;
        this.enabled = enabled;
    }

    /** 获取用户 ID。 */
    public String getUserId() {
        return userId;
    }

    /** 获取偏好类型。 */
    public String getPrefType() {
        return prefType;
    }

    /** 获取是否启用。 */
    public Boolean getEnabled() {
        return enabled;
    }

}
