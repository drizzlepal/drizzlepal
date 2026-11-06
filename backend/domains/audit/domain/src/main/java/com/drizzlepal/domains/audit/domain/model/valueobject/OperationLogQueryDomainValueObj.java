package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 操作日志分页查询条件：全字段可空，为空即不过滤。
 */
public class OperationLogQueryDomainValueObj implements DomainValueObject {

    private final int page;

    private final int size;

    private final LocalDateTime timeFrom;

    private final LocalDateTime timeTo;

    private final String userId;

    private final String module;

    private final String action;

    private final String result;

    private final String traceId;

    private final String keyword;

    public OperationLogQueryDomainValueObj(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo,
            String userId, String module, String action, String result, String traceId,
            String keyword) {
        this.page = page;
        this.size = size;
        this.timeFrom = timeFrom;
        this.timeTo = timeTo;
        this.userId = userId;
        this.module = module;
        this.action = action;
        this.result = result;
        this.traceId = traceId;
        this.keyword = keyword;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public LocalDateTime getTimeFrom() {
        return timeFrom;
    }

    public LocalDateTime getTimeTo() {
        return timeTo;
    }

    public String getUserId() {
        return userId;
    }

    public String getModule() {
        return module;
    }

    public String getAction() {
        return action;
    }

    public String getResult() {
        return result;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getKeyword() {
        return keyword;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        OperationLogQueryDomainValueObj that = (OperationLogQueryDomainValueObj) o;
        return page == that.page && size == that.size && timeFrom.equals(that.timeFrom)
                && timeTo.equals(that.timeTo) && userId.equals(that.userId) && module.equals(that.module)
                && action.equals(that.action) && result.equals(that.result) && traceId.equals(that.traceId)
                && keyword.equals(that.keyword);
    }

    @Override
    public int hashCode() {
        int result = Integer.hashCode(page);
        result = 31 * result + Integer.hashCode(size);
        result = 31 * result + timeFrom.hashCode();
        result = 31 * result + timeTo.hashCode();
        result = 31 * result + userId.hashCode();
        result = 31 * result + module.hashCode();
        result = 31 * result + action.hashCode();
        result = 31 * result + Integer.hashCode(result);
        result = 31 * result + traceId.hashCode();
        result = 31 * result + keyword.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "OperationLogQueryDomainValueObj{page=" + page + ", size=" + size + ", timeFrom=" + timeFrom
                + ", timeTo=" + timeTo + ", userId='" + userId + "', module='" + module + "', action='" + action
                + "', result='" + result + "', traceId='" + traceId + "', keyword='" + keyword + "'}";
    }

}
