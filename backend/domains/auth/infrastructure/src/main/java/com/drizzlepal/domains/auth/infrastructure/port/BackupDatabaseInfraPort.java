package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.auth.application.exception.BackupImportFailedAppException;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentityDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableMetadataDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.BackupDatabasePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.RowConsumerDomainPort;
import com.drizzlepal.domains.auth.domain.model.valueobject.ScriptFileDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.exception.BackupDatabaseInfraException;

/**
 * 备份数据库端口实现：纯 JDBC 访问 information_schema 与 pg 系统目录枚举表/列/主键/外键， 按 schema.table
 * 限定名查询（不依赖 search_path）；导入在单事务内执行并尽力关闭/恢复外键触发器。
 */
@Component
public class BackupDatabaseInfraPort implements BackupDatabasePortDomainPort, InfrastructurePort {

    /** 查询需备份的基表 SQL（排除系统 schema、Liquibase 表与审计/运行时日志表）。 */
    private static final String SELECT_TABLES_SQL = "SELECT table_schema, table_name FROM information_schema.tables "
            + "WHERE table_type = 'BASE TABLE' AND table_schema NOT IN ('information_schema', 'pg_catalog') "
            + "AND table_schema NOT LIKE 'pg\\_%' AND table_name NOT LIKE 'databasechangelog%' "
            + "AND table_name NOT LIKE 'operation_logs%' AND table_name NOT LIKE 'audit_logs%' "
            + "AND table_name NOT LIKE 'runtime_logs%' "
            + "ORDER BY table_schema, table_name";

    /** 查询外键依赖 SQL（子表→父表）。 */
    private static final String SELECT_FOREIGN_KEYS_SQL = "SELECT child_ns.nspname, child.relname, "
            + "ref_ns.nspname, ref.relname FROM pg_constraint con " + "JOIN pg_class child ON child.oid = con.conrelid "
            + "JOIN pg_namespace child_ns ON child_ns.oid = child.relnamespace "
            + "JOIN pg_class ref ON ref.oid = con.confrelid "
            + "JOIN pg_namespace ref_ns ON ref_ns.oid = ref.relnamespace WHERE con.contype = 'f'";

    /** 本域数据源。 */
    private final DataSource dataSource;

    /**
     * 构造备份数据库端口实现。
     *
     * @param dataSource 本域数据源
     */
    public BackupDatabaseInfraPort(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<TableIdentityDomainValueObj> listTables() {
        List<TableIdentityDomainValueObj> tables = new ArrayList<>();
        Map<String, List<TableIdentityDomainValueObj>> parentsByTable = loadForeignKeys();
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(SELECT_TABLES_SQL);
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                tables.add(new TableIdentityDomainValueObj(resultSet.getString(1), resultSet.getString(2)));
            }
        } catch (SQLException e) {
            throw new BackupDatabaseInfraException("枚举备份表失败: " + e.getMessage(), e);
        }
        return sortByDependency(tables, parentsByTable);
    }

    @Override
    public TableMetadataDomainValueObj describeTable(TableIdentityDomainValueObj table) {
        String regClassName = table.quoteIdentifier(true) + "." + table.quoteIdentifier(false);
        return new TableMetadataDomainValueObj(table, loadColumns(table), loadPrimaryKey(regClassName),
                loadReferencedTables(regClassName));
    }

    @Override
    public long readTableRows(TableIdentityDomainValueObj table, TableMetadataDomainValueObj metadata,
            RowConsumerDomainPort consumer) {
        String sql = "SELECT * FROM " + table.quoteIdentifier(true) + "." + table.quoteIdentifier(false);
        int columnCount = metadata.getColumns().size();
        long rowCount = 0;
        try (Connection connection = dataSource.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql, ResultSet.TYPE_FORWARD_ONLY,
                    ResultSet.CONCUR_READ_ONLY)) {
                statement.setFetchSize(1000);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        Object[] row = new Object[columnCount];
                        for (int i = 0; i < columnCount; i++) {
                            row[i] = resultSet.getObject(i + 1);
                        }
                        consumer.accept(row);
                        rowCount++;
                    }
                }
            } finally {
                connection.rollback();
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new BackupDatabaseInfraException("读取备份表数据失败 " + table.getKey() + ": " + e.getMessage(), e);
        }
        return rowCount;
    }

    @Override
    public void executeScript(List<ScriptFileDomainValueObj> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        try (Connection connection = dataSource.getConnection()) {
            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                disableTriggers(connection);
                executeStatements(connection, files);
                connection.commit();
            } finally {
                restoreTriggerMode(connection);
                connection.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new BackupDatabaseInfraException("执行备份导入失败: " + e.getMessage(), e);
        }
    }

    private List<String> loadColumns(TableIdentityDomainValueObj table) {
        String sql = "SELECT column_name FROM information_schema.columns "
                + "WHERE table_schema = ? AND table_name = ? ORDER BY ordinal_position";
        List<String> columns = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, table.getSchema());
            statement.setString(2, table.getTable());
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    columns.add(resultSet.getString(1));
                }
            }
        } catch (SQLException e) {
            throw new BackupDatabaseInfraException("读取表列信息失败 " + table.getKey() + ": " + e.getMessage(), e);
        }
        return columns;
    }

    private List<String> loadPrimaryKey(String regClassName) {
        String sql = "SELECT a.attname FROM pg_index i "
                + "JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY (i.indkey) "
                + "WHERE i.indrelid = CAST(? AS regclass) AND i.indisprimary "
                + "ORDER BY array_position(i.indkey, a.attnum)";
        List<String> primaryKeyColumns = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, regClassName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    primaryKeyColumns.add(resultSet.getString(1));
                }
            }
        } catch (SQLException e) {
            throw new BackupDatabaseInfraException("读取表主键失败 " + regClassName + ": " + e.getMessage(), e);
        }
        return primaryKeyColumns;
    }

    private List<TableIdentityDomainValueObj> loadReferencedTables(String regClassName) {
        String sql = "SELECT ref_ns.nspname, ref.relname FROM pg_constraint con "
                + "JOIN pg_class ref ON ref.oid = con.confrelid "
                + "JOIN pg_namespace ref_ns ON ref_ns.oid = ref.relnamespace "
                + "WHERE con.conrelid = CAST(? AS regclass) AND con.contype = 'f'";
        List<TableIdentityDomainValueObj> referencedTables = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, regClassName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    referencedTables
                            .add(new TableIdentityDomainValueObj(resultSet.getString(1), resultSet.getString(2)));
                }
            }
        } catch (SQLException e) {
            throw new BackupDatabaseInfraException("读取表外键失败 " + regClassName + ": " + e.getMessage(), e);
        }
        return referencedTables;
    }

    private Map<String, List<TableIdentityDomainValueObj>> loadForeignKeys() {
        Map<String, List<TableIdentityDomainValueObj>> parentsByTable = new HashMap<>();
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(SELECT_FOREIGN_KEYS_SQL);
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                TableIdentityDomainValueObj child = new TableIdentityDomainValueObj(resultSet.getString(1),
                        resultSet.getString(2));
                TableIdentityDomainValueObj parent = new TableIdentityDomainValueObj(resultSet.getString(3),
                        resultSet.getString(4));
                parentsByTable.computeIfAbsent(child.getKey(), key -> new ArrayList<>()).add(parent);
            }
        } catch (SQLException e) {
            throw new BackupDatabaseInfraException("读取外键依赖失败: " + e.getMessage(), e);
        }
        return parentsByTable;
    }

    private List<TableIdentityDomainValueObj> sortByDependency(List<TableIdentityDomainValueObj> tables,
            Map<String, List<TableIdentityDomainValueObj>> parentsByTable) {
        return new DependencySortDomainInfraPort(tables, parentsByTable).sorted();
    }

    private void disableTriggers(Connection connection) {
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET session_replication_role = replica;");
        } catch (SQLException e) {
            LogUtils.warn("关闭外键触发器失败（继续执行导入）message={}", e.getMessage());
        }
    }

    private void restoreTriggerMode(Connection connection) {
        try (Statement statement = connection.createStatement()) {
            statement.execute("RESET session_replication_role;");
        } catch (SQLException e) {
            LogUtils.warn("恢复 session_replication_role 失败 message={}", e.getMessage());
        }
    }

    private void executeStatements(Connection connection, List<ScriptFileDomainValueObj> files) {
        for (ScriptFileDomainValueObj file : files) {
            for (int i = 0; i < file.getStatements().size(); i++) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute(file.getStatements().get(i));
                } catch (SQLException e) {
                    rollbackQuietly(connection);
                    throw new BackupImportFailedAppException("导入脚本执行失败 file=" + file.getName() + " statementIndex="
                            + (i + 1) + " message=" + e.getMessage(), e);
                }
            }
        }
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            LogUtils.warn("导入失败后回滚异常 message={}", e.getMessage());
        }
    }
}
