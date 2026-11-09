package com.drizzlepal.domains.message.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 标记全部已读的结果。 */
public class ReadAllAppDto implements ApplicationDto {

    /**
     * 是否成功
     */
    private final boolean success;

    /**
     * 实际标记已读的记录数
     */
    private final int processedCount;

    /**
     * 构造标记全部已读结果。
     *
     * @param success
     *        是否成功
     * @param processedCount
     *        实际标记已读的记录数
     */
    public ReadAllAppDto(boolean success, int processedCount) {
        this.success = success;
        this.processedCount = processedCount;
    }

    /** 是否成功。 */
    public boolean isSuccess() {
        return success;
    }

    /** 获取实际标记已读的记录数。 */
    public int getProcessedCount() {
        return processedCount;
    }

}
