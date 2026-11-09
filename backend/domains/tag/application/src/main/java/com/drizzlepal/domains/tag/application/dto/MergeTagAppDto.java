package com.drizzlepal.domains.tag.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/**
 * 合并标签命令：把源标签（被合并方）合并进目标标签（存留方）。
 *
 * <p>
 * 合并后源标签的类别/别名并入目标标签，其跨域引用统一重映射到目标标签，源标签软删除。
 * </p>
 */
public class MergeTagAppDto implements ApplicationDto {

    /** 源标签ID（被合并方）。 */
    private final String sourceId;

    /** 目标标签ID（存留方）。 */
    private final String targetId;

    /**
     * 构造合并标签命令。
     *
     * @param sourceId
     *        源标签ID（被合并方）
     * @param targetId
     *        目标标签ID（存留方）
     */
    public MergeTagAppDto(String sourceId, String targetId) {
        this.sourceId = sourceId;
        this.targetId = targetId;
    }

    /** 获取源标签ID（被合并方）。 */
    public String getSourceId() {
        return sourceId;
    }

    /** 获取目标标签ID（存留方）。 */
    public String getTargetId() {
        return targetId;
    }

}
