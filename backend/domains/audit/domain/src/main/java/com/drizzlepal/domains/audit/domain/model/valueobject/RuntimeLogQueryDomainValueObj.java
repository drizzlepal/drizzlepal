package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 运行日志分页查询条件：全字段可空，为空即不过滤。
 */
public class RuntimeLogQueryDomainValueObj implements DomainValueObject {

    /** 分页页码，从 1 开始。 */
    private final int page;

    /** 分页大小，每页记录数。 */
    private final int size;

    /** 开始时间（含），为空则不过滤。 */
    private final LocalDateTime timeFrom;

    /** 结束时间（含），为空则不过滤。 */
    private final LocalDateTime timeTo;

    /** 日志级别过滤条件，如 WARN/ERROR。 */
    private final String level;

    /** 服务名过滤条件。 */
    private final String service;

    /** 链路 ID 过滤条件。 */
    private final String traceId;

    /** 日志器关键字过滤条件。 */
    private final String loggerKeyword;

    /** 消息关键字过滤条件。 */
    private final String messageKeyword;

    /**
     * 构造运行日志分页查询条件。
     *
     * @param page          分页页码，从 1 开始
     * @param size          分页大小
     * @param timeFrom      开始时间（含），为空则不过滤
     * @param timeTo        结束时间（含），为空则不过滤
     * @param level         日志级别过滤条件
     * @param service       服务名过滤条件
     * @param traceId       链路 ID 过滤条件
     * @param loggerKeyword 日志器关键字过滤条件
     * @param messageKeyword 消息关键字过滤条件
     */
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

    /** 获取日志级别过滤条件。 */
    public String getLevel() {
        return level;
    }

    /** 获取服务名过滤条件。 */
    public String getService() {
        return service;
    }

    /** 获取链路 ID 过滤条件。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取日志器关键字过滤条件。 */
    public String getLoggerKeyword() {
        return loggerKeyword;
    }

    /** 获取消息关键字过滤条件。 */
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
