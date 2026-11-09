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

    /** 获取会话ID。 */
    public String getSessionId() {
        return sessionId;
    }

    /** 获取提供商ID。 */
    public String getProviderId() {
        return providerId;
    }

    /** 获取模型。 */
    public String getModel() {
        return model;
    }

    /** 获取消息内容。 */
    public String getContent() {
        return content;
    }

    /** 获取用户ID。 */
    public String getUserId() {
        return userId;
    }
}