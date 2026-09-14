package com.drizzlepal.domains.common.infrastructure.persistence.translate;

import java.sql.SQLException;

import com.drizzlepal.domains.common.infrastructure.exception.DuplicateKeyException;
import com.drizzlepal.domains.common.infrastructure.exception.RepositoryException;

/**
 * 数据源异常翻译抽象基类，按 SQLState 与各厂商错误特征将 {@link SQLException} 映射为
 * {@link RepositoryException} 体系。
 *
 * <p>
 * 支持 PostgreSQL(23505)、MySQL(23000/1062)、SQL
 * Server(23000)、Oracle(23000/ORA-00001) 的 唯一键冲突归一化为
 * {@link DuplicateKeyException}；其余技术异常统一收敛为 {@link RepositoryException}。
 * 业务域若需更精细的映射可覆写 {@link #isDuplicateKey(SQLException)} 或
 * {@link #translate(SQLException, String)}。
 * </p>
 */
public abstract class AbstractDataSourceExceptionTranslator implements DataSourceExceptionTranslator {

    @Override
    public RepositoryException translate(SQLException ex, String context) {
        if (isDuplicateKey(ex)) {
            return new DuplicateKeyException(context + " 唯一键冲突");
        }
        return new RepositoryException(context + " 数据访问失败", ex);
    }

    /**
     * 判断异常是否为唯一键冲突。
     *
     * @param ex
     *        数据库异常
     * @return 是唯一键冲突返回 {@code true}
     */
    protected boolean isDuplicateKey(SQLException ex) {
        String sqlState = ex.getSQLState();
        if ("23505".equals(sqlState) || "23000".equals(sqlState)) {
            return true;
        }
        String message = ex.getMessage();
        if (message != null) {
            String lower = message.toLowerCase();
            return lower.contains("duplicate") || lower.contains("unique") || lower.contains("ora-00001")
                    || lower.contains("1062");
        }
        return false;
    }
}
