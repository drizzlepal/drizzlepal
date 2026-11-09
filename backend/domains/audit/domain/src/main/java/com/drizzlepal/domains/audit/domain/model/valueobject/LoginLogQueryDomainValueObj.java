package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 登录日志分页查询条件：全字段可空，为空即不过滤。
 */
public class LoginLogQueryDomainValueObj implements DomainValueObject {

    /** 分页页码，从 1 开始。 */
    private final int page;

    /** 分页大小，每页记录数。 */
    private final int size;

    /** 开始时间（含），为空则不过滤。 */
    private final LocalDateTime timeFrom;

    /** 结束时间（含），为空则不过滤。 */
    private final LocalDateTime timeTo;

    /** 登录事件类型过滤条件。 */
    private final String eventType;

    /** 登录标识（账号/手机号等）过滤条件。 */
    private final String identifier;

    /** 终端类型过滤条件。 */
    private final String terminal;

    /** 链路 ID 过滤条件。 */
    private final String traceId;

    /** 关键字过滤条件。 */
    private final String keyword;

    /**
     * 构造登录日志分页查询条件。
     *
     * @param page       分页页码，从 1 开始
     * @param size       分页大小
     * @param timeFrom   开始时间（含），为空则不过滤
     * @param timeTo     结束时间（含），为空则不过滤
     * @param eventType  登录事件类型过滤条件
     * @param identifier 登录标识过滤条件
     * @param terminal   终端类型过滤条件
     * @param traceId    链路 ID 过滤条件
     * @param keyword    关键字过滤条件
     */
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

    /** 获取分页页码，从 1 开始。 */
    public int getPage() {
        return page;
    }

    /** 获取分页大小。 */
    public int getSize() {
        return size;
    }

    /** 获取开始时间（含）。 */
    public LocalDateTime getTimeFrom() {
        return timeFrom;
    }

    /** 获取结束时间（含）。 */
    public LocalDateTime getTimeTo() {
        return timeTo;
    }

    /** 获取登录事件类型过滤条件。 */
    public String getEventType() {
        return eventType;
    }

    /** 获取登录标识过滤条件。 */
    public String getIdentifier() {
        return identifier;
    }

    /** 获取终端类型过滤条件。 */
    public String getTerminal() {
        return terminal;
    }

    /** 获取链路 ID 过滤条件。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取关键字过滤条件。 */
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
