package com.drizzlepal.domains.common.domain.port;

public interface DomainLogger extends DomainPort {

    void operation(String format, Object... args);

    void operation(Throwable throwable, String format, Object... args);

    void audit(String format, Object... args);

    void debug(String format, Object... args);

    void info(String format, Object... args);

    void warn(String format, Object... args);

    void error(String format, Object... args);

    void error(Throwable throwable, String format, Object... args);

}
