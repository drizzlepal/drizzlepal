package com.drizzlepal.domains.tag.infrastructure.logging;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

@Component
public class DomainLoggerAdapter implements DomainLogger {

    @Override
    public void operation(String format, Object... args) {
        LogUtils.operation(format, args);
    }

    @Override
    public void operation(Throwable throwable, String format, Object... args) {
        LogUtils.operation(throwable, format, args);
    }

    @Override
    public void audit(String format, Object... args) {
        LogUtils.audit(format, args);
    }

    @Override
    public void debug(String format, Object... args) {
        LogUtils.debug(format, args);
    }

    @Override
    public void info(String format, Object... args) {
        LogUtils.info(format, args);
    }

    @Override
    public void warn(String format, Object... args) {
        LogUtils.warn(format, args);
    }

    @Override
    public void error(String format, Object... args) {
        LogUtils.error(format, args);
    }

    @Override
    public void error(Throwable throwable, String format, Object... args) {
        LogUtils.error(throwable, format, args);
    }

}
