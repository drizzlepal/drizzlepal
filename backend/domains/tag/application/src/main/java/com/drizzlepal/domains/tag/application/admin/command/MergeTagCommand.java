package com.drizzlepal.domains.tag.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/**
 * 合并标签命令：把源标签（被合并方）合并进目标标签（存留方）。
 *
 * <p>
 * 合并后源标签的类别/别名并入目标标签，其跨域引用统一重映射到目标标签，源标签软删除。
 * </p>
 */
public class MergeTagCommand extends AbstractApplicationCommand {

    private final String sourceId;

    private final String targetId;

    /**
     * 构造合并标签命令。
     *
     * @param sourceId
     *        源标签ID（被合并方）
     * @param targetId
     *        目标标签ID（存留方）
     */
    public MergeTagCommand(String sourceId, String targetId) {
        this.sourceId = sourceId;
        this.targetId = targetId;
    }

    public String getSourceId() {
        return sourceId;
    }

    public String getTargetId() {
        return targetId;
    }

}
