package com.drizzlepal.domains.agentic.application.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 消息结果视图。 */
@Data
@AllArgsConstructor
public class MessageAppDto implements ApplicationDto {

    /**
     * 消息ID
     */
    private String id;
    /**
     * 会话ID
     */
    private String sessionId;
    /**
     * 消息角色
     */
    private String role;
    /**
     * 消息内容
     */
    private String content;
    /**
     * Token 数量
     */
    private Integer tokens;
    /**
     * 元数据
     */
    private String metadata;
    /**
     * 创建人
     */
    private String createdBy;
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}