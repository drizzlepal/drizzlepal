package com.drizzlepal.domains.common.domain.port;

import java.util.Map;

public interface DomainLogger extends DomainPort {

    void trace(long costMs, String desc, Map<String, Object> params);

    void audit(String format, Object... args);

    void debug(String format, Object... args);

    void info(String format, Object... args);

    void warn(String format, Object... args);

    void error(String format, Object... args);

    void error(Throwable throwable, String format, Object... args);

}
