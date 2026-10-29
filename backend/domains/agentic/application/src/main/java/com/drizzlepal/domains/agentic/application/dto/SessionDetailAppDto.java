package com.drizzlepal.domains.agentic.application.dto;

import java.util.List;
import lombok.Data;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 会话详情结果（含消息列表）。 */
@Data
public class SessionDetailAppDto  implements ApplicationDto{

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
    private List<MessageAppDto> messages;
}