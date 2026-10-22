package com.drizzlepal.domains.message.application.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 查询评论列表分页命令。 */
public class CommentPageQuery extends AbstractApplicationCommand {

    private final String targetType;

    private final String targetId;

    private final int page;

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
    public CommentPageQuery(String targetType, String targetId, int page, int size) {
        this.targetType = targetType;
        this.targetId = targetId;
        this.page = page;
        this.size = size;
    }

    public String getTargetType() {
        return targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

}
