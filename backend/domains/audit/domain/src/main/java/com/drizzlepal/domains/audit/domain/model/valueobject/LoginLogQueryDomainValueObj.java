package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 登录日志分页查询条件：全字段可空，为空即不过滤。
 */
public class LoginLogQueryDomainValueObj implements DomainValueObject {

    private final int page;

    private final int size;

    private final LocalDateTime timeFrom;

    private final LocalDateTime timeTo;

    private final String eventType;

    private final String identifier;

    private final String terminal;

    private final String traceId;

    private final String keyword;

    public LoginLogQueryDomainValueObj(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo,
            String eventType, String identifier, String terminal, String traceId,
            String keyword) {
        this.page = page;
        this.size = size;
        this.timeFrom = timeFrom;
        this.timeTo = timeTo;
        this.eventType = eventType;
        this.identifier = identifier;
        this.terminal = terminal;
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

    public String getEventType() {
        return eventType;
    }

    public String getIdentifier() {
        return identifier;
    }

    public String getTerminal() {
        return terminal;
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
        LoginLogQueryDomainValueObj that = (LoginLogQueryDomainValueObj) o;
        return page == that.page && size == that.size && timeFrom.equals(that.timeFrom)
                && timeTo.equals(that.timeTo) && eventType.equals(that.eventType)
                && identifier.equals(that.identifier) && terminal.equals(that.terminal)
                && traceId.equals(that.traceId) && keyword.equals(that.keyword);
    }

    @Override
    public int hashCode() {
        int result = Integer.hashCode(page);
        result = 31 * result + Integer.hashCode(size);
        result = 31 * result + timeFrom.hashCode();
        result = 31 * result + timeTo.hashCode();
        result = 31 * result + eventType.hashCode();
        result = 31 * result + identifier.hashCode();
        result = 31 * result + terminal.hashCode();
        result = 31 * result + traceId.hashCode();
        result = 31 * result + keyword.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "LoginLogQueryDomainValueObj{page=" + page + ", size=" + size + ", timeFrom=" + timeFrom
                + ", timeTo=" + timeTo + ", eventType='" + eventType + "', identifier='" + identifier
                + "', terminal='" + terminal + "', traceId='" + traceId + "', keyword='" + keyword + "'}";
    }

}
