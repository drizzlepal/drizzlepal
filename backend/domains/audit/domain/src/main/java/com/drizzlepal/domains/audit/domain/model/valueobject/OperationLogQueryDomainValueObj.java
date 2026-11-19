package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.time.LocalDateTime;

/**
 * 操作日志分页查询条件：全字段可空，为空即不过滤。
 */
public class OperationLogQueryDomainValueObj implements DomainValueObject {

    /** 分页页码，从 1 开始。 */
    private final int page;

    /** 分页大小，每页记录数。 */
    private final int size;

    /** 开始时间（含），为空则不过滤。 */
    private final LocalDateTime timeFrom;

    /** 结束时间（含），为空则不过滤。 */
    private final LocalDateTime timeTo;

    /** 用户 ID 过滤条件。 */
    private final String userId;

    /** 模块名过滤条件。 */
    private final String module;

    /** 操作动作过滤条件。 */
    private final String action;

    /** 操作结果过滤条件。 */
    private final String result;

    /** 链路 ID 过滤条件。 */
    private final String traceId;

    /** 关键字过滤条件。 */
    private final String keyword;

    /** 省份过滤条件。 */
    private final String province;

    /** 城市过滤条件。 */
    private final String city;

    /**
     * 构造操作日志分页查询条件。
     *
     * @param page    分页页码，从 1 开始
     * @param size    分页大小
     * @param timeFrom 开始时间（含），为空则不过滤
     * @param timeTo   结束时间（含），为空则不过滤
     * @param userId   用户 ID 过滤条件
     * @param module   模块名过滤条件
     * @param action   操作动作过滤条件
     * @param result   操作结果过滤条件
     * @param traceId  链路 ID 过滤条件
     * @param keyword  关键字过滤条件
     * @param province 省份过滤条件
     * @param city     城市过滤条件
     */
    public OperationLogQueryDomainValueObj(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo,
            String userId, String module, String action, String result, String traceId,
            String keyword, String province, String city) {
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
        this.province = province;
        this.city = city;
    }

    /**
     * 兼容旧版构造函数（无 province/city 参数）。
     */
    public OperationLogQueryDomainValueObj(int page, int size, LocalDateTime timeFrom, LocalDateTime timeTo,
            String userId, String module, String action, String result, String traceId,
            String keyword) {
        this(page, size, timeFrom, timeTo, userId, module, action, result, traceId, keyword, null, null);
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

    /** 获取用户 ID 过滤条件。 */
    public String getUserId() {
        return userId;
    }

    /** 获取模块名过滤条件。 */
    public String getModule() {
        return module;
    }

    /** 获取操作动作过滤条件。 */
    public String getAction() {
        return action;
    }

    /** 获取操作结果过滤条件。 */
    public String getResult() {
        return result;
    }

    /** 获取链路 ID 过滤条件。 */
    public String getTraceId() {
        return traceId;
    }

    /** 获取关键字过滤条件。 */
    public String getKeyword() {
        return keyword;
    }

    /** 获取省份过滤条件。 */
    public String getProvince() {
        return province;
    }

    /** 获取城市过滤条件。 */
    public String getCity() {
        return city;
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
                && keyword.equals(that.keyword) && province.equals(that.province) && city.equals(that.city);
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
        result = 31 * result + province.hashCode();
        result = 31 * result + city.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "OperationLogQueryDomainValueObj{page=" + page + ", size=" + size + ", timeFrom=" + timeFrom
                + ", timeTo=" + timeTo + ", userId='" + userId + "', module='" + module + "', action='" + action
                + "', result='" + result + "', traceId='" + traceId + "', keyword='" + keyword
                + "', province='" + province + "', city='" + city + "'}";
    }

}
