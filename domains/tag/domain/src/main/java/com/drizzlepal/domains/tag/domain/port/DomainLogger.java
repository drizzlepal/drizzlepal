package com.drizzlepal.domains.tag.domain.port;

/** 标签领域日志端口。 */
public interface DomainLogger {

    void operation(String format, Object... args);

    void operation(Throwable throwable, String format, Object... args);

    void audit(String format, Object... args);

    void debug(String format, Object... args);

    void info(String format, Object... args);

    void warn(String format, Object... args);

    void error(String format, Object... args);

    void error(Throwable throwable, String format, Object... args);

}
