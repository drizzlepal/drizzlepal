package com.drizzlepal.domains.auth.domain.port;

/**
 * 领域日志端口：供领域层与应用层记录操作/审计等分类日志，由基础设施层提供适配实现。
 * <p>
 * 领域层与应用层不直接依赖具体日志实现，仅依赖本端口，便于切换日志输出目标（文件/MQ/DB）。
 */
public interface DomainLogger {

    /** 记录一条操作日志（INFO 级别，OPERATION 分类）。 */
    void operation(String format, Object... args);

    /** 记录一条带异常的操作日志（ERROR 级别，OPERATION 分类）。 */
    void operation(Throwable throwable, String format, Object... args);

    /** 记录一条审计日志（INFO 级别，AUDIT 分类），用于安全敏感事件。 */
    void audit(String format, Object... args);

    /** 记录一条常规 DEBUG 日志（无分类）。 */
    void debug(String format, Object... args);

    /** 记录一条常规 INFO 日志（无分类）。 */
    void info(String format, Object... args);

    /** 记录一条常规 WARN 日志（无分类）。 */
    void warn(String format, Object... args);

    /** 记录一条常规 ERROR 日志（无分类）。 */
    void error(String format, Object... args);

    /** 记录一条带异常的常规 ERROR 日志（无分类）。 */
    void error(Throwable throwable, String format, Object... args);

}
