package com.drizzlepal.domains.common.infrastructure.logging;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.component.AbstractInfrastructureComponent;

/**
 * {@link DomainLogger} 端口适配实现：委托 {@link LogUtils} 写入分类日志（操作/审计/常规）， 由日志体系（异步
 * Appender + 按 Marker 拆分文件）落地。由 {@code CommonInfrastructureAutoConfiguration} 以
 * {@code @ConditionalOnMissingBean} 自动装配，各业务域无需重复实现。
 */
public class DomainLoggerAdapter extends AbstractInfrastructureComponent implements DomainLogger {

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
