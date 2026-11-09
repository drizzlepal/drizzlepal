package com.drizzlepal.domains.audit.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

/**
 * 操作日志分页响应体。
 */
public class OperationLogPageInfraResult implements InfrastructureResponse {

    /**
     * 操作日志记录列表
     */
    private List<OperationLogInfraResult> records;

    /**
     * 总记录数
     */
    private long total;

    /**
     * 当前页码
     */
    private int page;

    /**
     * 每页数量
     */
    private int size;

    /** 无参构造。 */
    public OperationLogPageInfraResult() {}

    /** 全参构造。 */
    public OperationLogPageInfraResult(List<OperationLogInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    /** 获取操作日志记录列表。 */
    public List<OperationLogInfraResult> getRecords() {
        return records;
    }

    /** 获取总记录数。 */
    public long getTotal() {
        return total;
    }

    /** 获取当前页码。 */
    public int getPage() {
        return page;
    }

    /** 获取每页数量。 */
    public int getSize() {
        return size;
    }

}
