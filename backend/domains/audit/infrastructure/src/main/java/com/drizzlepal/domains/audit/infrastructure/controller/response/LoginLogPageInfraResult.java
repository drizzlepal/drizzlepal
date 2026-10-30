package com.drizzlepal.domains.audit.infrastructure.controller.response;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.util.List;

/**
 * 登录日志分页响应体。
 */
public  class LoginLogPageInfraResult implements InfrastructureResponse {

    private List<LoginLogInfraResult> records;

    private long total;

    private int page;

    private int size;

    /** 无参构造。 */
    public LoginLogPageInfraResult () {}

    /** 全参构造。 */
    public LoginLogPageInfraResult (List<LoginLogInfraResult> records, long total, int page, int size) {
        this.records = records;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<LoginLogInfraResult> getRecords() {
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
