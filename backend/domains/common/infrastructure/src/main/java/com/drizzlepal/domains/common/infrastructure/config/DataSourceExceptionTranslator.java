package com.drizzlepal.domains.common.infrastructure.config;

import java.sql.SQLException;

import com.drizzlepal.domains.common.infrastructure.exception.RepositoryException;

/**
 * 数据源技术异常翻译器：将 JDBC/驱动抛出的 {@link SQLException} 等转换为领域/应用层可理解的
 * {@link RepositoryException} 体系，屏蔽各厂商实现差异。
 *
 * <p>
 * 各业务域仓储实现在基础设施层调用本翻译器，确保技术异常在基础设施层即被截住转换，不向上泄漏。
 * </p>
 */
public interface DataSourceExceptionTranslator {

    /**
     * 将 JDBC 技术异常翻译为仓储异常。
     *
     * @param ex
     *        JDBC 异常
     * @param context
     *        上下文描述
     * @return 仓储异常
     */
    RepositoryException translate(SQLException ex, String context);
}
