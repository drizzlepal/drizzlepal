package com.drizzlepal.domains.agentic.application.dto;

import java.util.List;
import lombok.Data;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 会话详情结果（含消息列表）。 */
@Data
public class SessionDetailAppDto implements ApplicationDto {

    /**
     * 会话ID
     */
    private String id;
    /**
     * 会话标题
     */
    private String title;
    /**
     * 提供商ID
     */
    private String providerId;
    /**
     * 模型
     */
    private String model;
    /**
     * 用户ID
     */
    private String userId;
    /**
     * 会话状态
     */
    private String status;
    /**
     * 消息数量
     */
    private int messageCount;
    /**
     * 创建人
     */
    private String createdBy;
    /**
     * 更新人
     */
    private String updatedBy;
    /**
     * 创建时间
     */
    private String createdAt;
    /**
     * 更新时间
     */
    private String updatedAt;
    /**
     * 消息列表
     */
    private List<MessageAppDto> messages;
}