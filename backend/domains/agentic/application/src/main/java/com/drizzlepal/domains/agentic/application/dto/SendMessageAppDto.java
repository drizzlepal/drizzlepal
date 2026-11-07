package com.drizzlepal.domains.agentic.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 发送消息命令。 */
public class SendMessageAppDto implements ApplicationDto {

    /**
     * 会话ID
     */
    private final String sessionId;
    /**
     * 提供商ID
     */
    private final String providerId;
    /**
     * 模型
     */
    private final String model;
    /**
     * 消息内容
     */
    private final String content;
    /**
     * 用户ID
     */
    private final String userId;

    /**
     * 构造发送消息命令。
     */
    public SendMessageAppDto(String sessionId, String providerId, String model, String content, String userId) {
        this.sessionId = sessionId;
        this.providerId = providerId;
        this.model = model;
        this.content = content;
        this.userId = userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getProviderId() {
        return providerId;
    }

    public String getModel() {
        return model;
    }

    public String getContent() {
        return content;
    }

    public String getUserId() {
        return userId;
    }
}