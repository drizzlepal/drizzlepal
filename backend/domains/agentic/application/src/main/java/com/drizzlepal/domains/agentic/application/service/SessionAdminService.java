package com.drizzlepal.domains.agentic.application.service;

import com.drizzlepal.domains.agentic.application.dto.CreateSessionCommand;
import com.drizzlepal.domains.agentic.application.dto.MessagePageResult;
import com.drizzlepal.domains.agentic.application.dto.MessageResult;
import com.drizzlepal.domains.agentic.application.dto.SendMessageCommand;
import com.drizzlepal.domains.agentic.application.dto.SessionDetailResult;
import com.drizzlepal.domains.agentic.application.dto.SessionPageResult;
import com.drizzlepal.domains.agentic.application.dto.SessionResult;
import com.drizzlepal.domains.agentic.application.dto.UpdateSessionCommand;

/** 会话管理服务接口。 */
public interface SessionAdminService {

    /**
     * 创建会话。
     */
    SessionResult create(CreateSessionCommand command, String operatorId);

    /**
     * 查询会话详情（含消息列表）。
     */
    SessionDetailResult findById(String id, String userId);

    /**
     * 按用户 ID 分页查询会话列表。
     */
    SessionPageResult pageByUserId(String userId, int page, int size, String status);

    /**
     * 更新会话标题/模型。
     */
    SessionResult update(UpdateSessionCommand command, String userId);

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
    MessageResult sendMessage(SendMessageCommand command, String userId);

    /**
     * 获取会话消息列表（分页）。
     */
    MessagePageResult getMessages(String sessionId, String userId, int page, int size);
}