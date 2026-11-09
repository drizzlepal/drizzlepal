package com.drizzlepal.domains.message.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 标记全部已读命令，可选指定消息 ID 列表。 */
public class MessageReadAllAppDto implements ApplicationDto {

    /**
     * 可选消息 ID 列表，为空或 null 表示标记当前用户全部未读消息
     */
    private final List<String> messageIds;

    /**
     * 构造标记全部已读命令。
     *
     * @param messageIds
     *        可选消息 ID 列表，为空或 null 表示标记当前用户全部未读消息
     */
    public MessageReadAllAppDto(List<String> messageIds) {
        this.messageIds = messageIds;
    }

    /** 获取消息ID列表。 */
    public List<String> getMessageIds() {
        return messageIds;
    }

}
