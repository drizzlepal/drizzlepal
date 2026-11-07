package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 创建会话命令。 */
public class CreateSessionAppDto implements ApplicationDto {

    /**
     * 会话标题
     */
    private final String title;
    /**
     * 提供商ID
     */
    private final String providerId;
    /**
     * 模型
     */
    private final String model;
    /**
     * 用户ID
     */
    private final String userId;

    /**
     * 构造创建会话命令。
     */
    public CreateSessionAppDto(String title, String providerId, String model, String userId) {
        this.title = title;
        this.providerId = providerId;
        this.model = model;
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public String getProviderId() {
        return providerId;
    }

    public String getModel() {
        return model;
    }

    public String getUserId() {
        return userId;
    }
}