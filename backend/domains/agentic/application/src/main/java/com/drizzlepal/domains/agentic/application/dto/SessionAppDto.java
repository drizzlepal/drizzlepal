package com.drizzlepal.domains.agentic.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 会话结果视图。 */
@Data
@AllArgsConstructor
public class SessionAppDto implements ApplicationDto {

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
     * 创建时间
     */
    private LocalDateTime createdAt;
    /**
     * 更新人
     */
    private String updatedBy;
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
    /**
     * 删除人
     */
    private String deletedBy;
    /**
     * 删除时间
     */
    private LocalDateTime deletedAt;

    /**
     * 消息列表（仅详情时填充）
     */
    private List<MessageAppDto> messages;
}