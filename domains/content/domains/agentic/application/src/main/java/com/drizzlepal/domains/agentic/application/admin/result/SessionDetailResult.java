package com.drizzlepal.domains.agentic.application.admin.result;

import java.util.List;
import lombok.Data;

/** 会话详情结果（含消息列表）。 */
@Data
public class SessionDetailResult {

    private String id;
    private String title;
    private String providerId;
    private String model;
    private String userId;
    private String status;
    private int messageCount;
    private String createdBy;
    private String updatedBy;
    private String createdAt;
    private String updatedAt;
    private List<MessageResult> messages;
}