package com.drizzlepal.domains.common.domain.port;

import java.util.Map;

public interface DomainLogger extends DomainPort {

    /**
     * 记录接口访问日志。
     *
     * @param startMs 开始时间毫秒
     * @param desc    操作描述
     * @param params  请求参数
     */
    void trace(long startMs, String desc, Map<String, Object> params);

    /**
     * 记录审计日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void audit(String format, Object... args);

    /**
     * 记录调试日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void debug(String format, Object... args);

    /**
     * 记录信息日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void info(String format, Object... args);

    /**
     * 记录警告日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void warn(String format, Object... args);

    /**
     * 记录错误日志。
     *
     * @param format 日志格式
     * @param args   日志参数
     */
    void error(String format, Object... args);

    /**
     * 记录错误日志。
     *
     * @param throwable 异常
     * @param format    日志格式
     * @param args      日志参数
     */
    void error(Throwable throwable, String format, Object... args);

}
