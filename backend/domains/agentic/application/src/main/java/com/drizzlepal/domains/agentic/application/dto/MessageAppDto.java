package com.drizzlepal.domains.agentic.application.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 消息结果视图。 */
@Data
@AllArgsConstructor
public class MessageAppDto  implements ApplicationDto{

    private String id;
    private String sessionId;
    private String role;
    private String content;
    private Integer tokens;
    private String metadata;
    private String createdBy;
    private LocalDateTime createdAt;
}