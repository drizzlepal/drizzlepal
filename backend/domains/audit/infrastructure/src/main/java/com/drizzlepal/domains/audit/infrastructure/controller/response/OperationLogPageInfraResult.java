package com.drizzlepal.domains.audit.infrastructure.controller.response;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

/**
 * 操作日志分页响应体。
 */
public  class OperationLogPageInfraResult implements InfrastructureResponse {

    private List<OperationLogInfraResult> records;

    private long total;

    private int page;

    private int size;

    /** 无参构造。 */
    public OperationLogPageInfraResult () {}

    /** 全参构造。 */
    public OperationLogPageInfraResult (List<OperationLogInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<OperationLogInfraResult> getRecords() {
        return records;
    }

    public long getTotal() {
        return total;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

}
