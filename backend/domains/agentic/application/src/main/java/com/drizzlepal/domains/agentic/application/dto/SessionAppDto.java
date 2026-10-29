package com.drizzlepal.domains.agentic.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 会话结果视图。 */
@Data
@AllArgsConstructor
public class SessionAppDto  implements ApplicationDto{

    private String id;
    private String title;
    private String providerId;
    private String model;
    private String userId;
    private String status;
    private int messageCount;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;
    private String deletedBy;
    private LocalDateTime deletedAt;

    // 消息列表（仅详情时填充）
    private List<MessageAppDto> messages;
}