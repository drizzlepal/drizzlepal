package com.drizzlepal.domains.message.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 查询评论列表分页命令。 */
public class CommentPageAppDto implements ApplicationDto {

    /**
     * 目标资源类型
     */
    private final String targetType;

    /**
     * 目标资源主键 ID
     */
    private final String targetId;

    /**
     * 页码，从 1 开始
     */
    private final int page;

    /**
     * 每页大小
     */
    private final int size;

    /**
     * 构造评论分页查询命令。
     *
     * @param targetType
     *        目标资源类型
     * @param targetId
     *        目标资源主键 ID
     * @param page
     *        页码，从 1 开始
     * @param size
     *        每页大小
     */
    public CommentPageAppDto(String targetType, String targetId, int page, int size) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.page = page;
        this.size = size;
    }

    /** 获取目标资源类型。 */
    public String getTargetType() {
        return targetType;
    }

    /** 获取目标资源主键 ID。 */
    public String getTargetId() {
        return targetId;
    }

    /** 获取页码，从 1 开始。 */
    public int getPage() {
        return page;
    }

    /** 获取每页大小。 */
    public int getSize() {
        return size;
    }

}
