package com.drizzlepal.commons.ai.model;

/**
 * 聊天角色。
 */
public enum ChatRole {

    /** 系统提示 */
    SYSTEM,

    /** 用户消息 */
    USER,

    /** 助手回复 */
    ASSISTANT,

    /** 工具调用结果 */
    TOOL
}
