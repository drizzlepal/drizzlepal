package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 运行日志分页查询条件：全字段可空，为空即不过滤。
 */
public class RuntimeLogQueryDomainValueObj implements DomainValueObject {

    private final int page;

    private final int size;

    private final LocalDateTime timeFrom;

    private final LocalDateTime timeTo;

    private final String level;

    private final String service;

    private final String traceId;

    private final String loggerKeyword;

    private final String messageKeyword;

    public RuntimeLogQueryDomainValueObj(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo,
            String level, String service, String traceId, String loggerKeyword,
            String messageKeyword) {
        this.page = page;
        this.size = size;
        this.timeFrom = timeFrom;
        this.timeTo = timeTo;
        this.level = level;
        this.service = service;
        this.traceId = traceId;
        this.loggerKeyword = loggerKeyword;
        this.messageKeyword = messageKeyword;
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

    public String getLevel() {
        return level;
    }

    public String getService() {
        return service;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getLoggerKeyword() {
        return loggerKeyword;
    }

    public String getMessageKeyword() {
        return messageKeyword;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        RuntimeLogQueryDomainValueObj that = (RuntimeLogQueryDomainValueObj) o;
        return page == that.page && size == that.size && timeFrom.equals(that.timeFrom)
                && timeTo.equals(that.timeTo) && level.equals(that.level) && service.equals(that.service)
                && traceId.equals(that.traceId) && loggerKeyword.equals(that.loggerKeyword)
                && messageKeyword.equals(that.messageKeyword);
    }

    @Override
    public int hashCode() {
        int result = Integer.hashCode(page);
        result = 31 * result + Integer.hashCode(size);
        result = 31 * result + timeFrom.hashCode();
        result = 31 * result + timeTo.hashCode();
        result = 31 * result + level.hashCode();
        result = 31 * result + service.hashCode();
        result = 31 * result + traceId.hashCode();
        result = 31 * result + loggerKeyword.hashCode();
        result = 31 * result + messageKeyword.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "RuntimeLogQueryDomainValueObj{page=" + page + ", size=" + size + ", timeFrom=" + timeFrom
                + ", timeTo=" + timeTo + ", level='" + level + "', service='" + service + "', traceId='" + traceId
                + "', loggerKeyword='" + loggerKeyword + "', messageKeyword='" + messageKeyword + "'}";
    }

}
