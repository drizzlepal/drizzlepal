package com.drizzlepal.domains.agentic.application.admin.result;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 消息结果视图。 */
@Data
@AllArgsConstructor
public class MessageResult {

    private String id;
    private String sessionId;
    private String role;
    private String content;
    private Integer tokens;
    private String metadata;
    private String createdBy;
    private LocalDateTime createdAt;
}