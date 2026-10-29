package com.drizzlepal.domains.agentic.application.service;

import com.drizzlepal.domains.agentic.application.dto.CreateSessionAppDto;
import com.drizzlepal.domains.agentic.application.dto.MessagePageAppDto;
import com.drizzlepal.domains.agentic.application.dto.MessageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SendMessageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionDetailAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionPageAppDto;
import com.drizzlepal.domains.agentic.application.dto.SessionAppDto;
import com.drizzlepal.domains.agentic.application.dto.UpdateSessionAppDto;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 会话管理服务接口。 */
public interface SessionAppService extends ApplicationService {

    /**
     * 创建会话。
     */
    SessionAppDto create(CreateSessionAppDto command, String operatorId);

    /**
     * 查询会话详情（含消息列表）。
     */
    SessionDetailAppDto findById(String id, String userId);

    /**
     * 按用户 ID 分页查询会话列表。
     */
    SessionPageAppDto pageByUserId(String userId, int page, int size, String status);

    /**
     * 更新会话标题/模型。
     */
    SessionAppDto update(UpdateSessionAppDto command, String userId);

    /**
     * 归档会话。
     */
    void archive(String id, String userId);

    /**
     * 恢复归档会话。
     */
    void restore(String id, String userId);

    /**
     * 删除会话（软删除）。
     */
    void delete(String id, String userId);

    /**
     * 发送消息（用户消息 + 自动触发助手回复占位）。
     */
    MessageAppDto sendMessage(SendMessageAppDto command, String userId);

    /**
     * 获取会话消息列表（分页）。
     */
    MessagePageAppDto getMessages(String sessionId, String userId, int page, int size);
}