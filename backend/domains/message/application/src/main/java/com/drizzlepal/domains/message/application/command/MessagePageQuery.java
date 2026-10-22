package com.drizzlepal.domains.message.application.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 查询我的消息分页命令。 */
public class MessagePageQuery extends AbstractApplicationCommand {

    private final int page;

    private final int size;

    private final Boolean readStatus;

    private final String relatedId;

    /**
     * 构造消息分页查询命令。
     *
     * @param page
     *        页码，从 1 开始
     * @param size
     *        每页大小
     * @param readStatus
     *        按已读状态过滤，不传则查全部
     * @param relatedId
     *        按关联业务 ID 过滤，不传则不过滤
     */
    public MessagePageQuery(int page, int size, Boolean readStatus, String relatedId) {
        this.page = page;
        this.size = size;
        this.readStatus = readStatus;
        this.relatedId = relatedId;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public Boolean getReadStatus() {
        return readStatus;
    }

    public String getRelatedId() {
        return relatedId;
    }

}
