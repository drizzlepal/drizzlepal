package com.drizzlepal.domains.message.application.result;

/** 标记全部已读的结果。 */
public class ReadAllResult {

    private final boolean success;

    private final int processedCount;

    /**
     * 构造标记全部已读结果。
     *
     * @param success
     *        是否成功
     * @param processedCount
     *        实际标记已读的记录数
     */
    public ReadAllResult(boolean success, int processedCount) {
        this.success = success;
        this.processedCount = processedCount;
    }

    public boolean isSuccess() {
        return success;
    }

    public int getProcessedCount() {
        return processedCount;
    }

}
