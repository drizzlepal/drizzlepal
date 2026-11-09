package com.drizzlepal.domains.message.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 查询我的消息分页命令。 */
public class MessagePageAppDto implements ApplicationDto {

    /**
     * 页码，从 1 开始
     */
    private final int page;

    /**
     * 每页大小
     */
    private final int size;

    /**
     * 已读状态过滤标志，不传则查全部
     */
    private final Boolean readStatus;

    /**
     * 关联业务 ID，按此过滤消息
     */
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
    public MessagePageAppDto(int page, int size, Boolean readStatus, String relatedId) {
        this.page = page;
        this.size = size;
        this.readStatus = readStatus;
        this.relatedId = relatedId;
    }

    /** 获取页码，从 1 开始。 */
    public int getPage() {
        return page;
    }

    /** 获取每页大小。 */
    public int getSize() {
        return size;
    }

    /** 获取已读状态过滤标志。 */
    public Boolean getReadStatus() {
        return readStatus;
    }

    /** 获取关联业务 ID。 */
    public String getRelatedId() {
        return relatedId;
    }

}
