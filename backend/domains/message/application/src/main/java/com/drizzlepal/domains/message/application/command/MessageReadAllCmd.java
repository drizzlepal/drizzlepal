package com.drizzlepal.domains.message.application.command;

import java.util.List;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 标记全部已读命令，可选指定消息 ID 列表。 */
public class MessageReadAllCmd extends AbstractApplicationCommand {

    private final List<String> messageIds;

    /**
     * 构造标记全部已读命令。
     *
     * @param messageIds
     *        可选消息 ID 列表，为空或 null 表示标记当前用户全部未读消息
     */
    public MessageReadAllCmd(List<String> messageIds) {
        this.messageIds = messageIds;
    }

    public List<String> getMessageIds() {
        return messageIds;
    }

}
