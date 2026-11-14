package com.drizzlepal.domains.auth.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.application.exception.BackupImportFailedAppException;
import com.drizzlepal.domains.auth.domain.model.valueobject.ScriptFileDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentityDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableMetadataDomainValueObj;
import com.drizzlepal.domains.auth.domain.port.RowConsumerDomainPort;
import com.drizzlepal.domains.auth.infrastructure.exception.BackupDatabaseInfraException;

/**
 * {@link BackupDatabaseInfraPort} 单元测试（Mockito，不依赖数据库）：JDBC 枚举表/元数据/行、
 * 导入脚本执行及触发器切换的正常与异常分支。
 */
class BackupDatabaseInfraPortTest {

    private static final TableIdentityDomainValueObj TABLE =
            new TableIdentityDomainValueObj("public", "users");

    private DataSource dataSource;
    private BackupDatabaseInfraPort port;

    @BeforeEach
    void setUp() throws SQLException {
        dataSource = mock(DataSource.class);
        port = new BackupDatabaseInfraPort(dataSource);
    }

    @Test
    void listTables_normal_returnsOrderedTables() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement fkPs = mock(PreparedStatement.class);
        ResultSet fkRs = mock(ResultSet.class);
        PreparedStatement tablePs = mock(PreparedStatement.class);
        ResultSet tableRs = mock(ResultSet.class);

        TestIo.input("dataSource", "mock");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(fkPs, tablePs);
        when(fkPs.executeQuery()).thenReturn(fkRs);
        when(fkRs.next()).thenReturn(false);
        when(tablePs.executeQuery()).thenReturn(tableRs);
        when(tableRs.next()).thenReturn(true, false);
        when(tableRs.getString(1)).thenReturn("public");
        when(tableRs.getString(2)).thenReturn("users");

        List<TableIdentityDomainValueObj> result = port.listTables();

        TestIo.output("tableCount", result.size());
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("public.users", result.get(0).getKey());
        verify(connection, times(2)).prepareStatement(anyString());
        verify(tableRs, times(1)).getString(1);
        verify(tableRs, times(1)).getString(2);
    }

    @Test
    void listTables_getConnectionThrows_throwsInfraException() throws SQLException {
        TestIo.input("failure", "getConnection");
        when(dataSource.getConnection()).thenThrow(new SQLException("conn down"));

        assertThrows(BackupDatabaseInfraException.class, () -> port.listTables());

        TestIo.output("thrown", true);
    }

    @Test
    void listTables_prepareStatementThrows_throwsInfraException() throws SQLException {
        Connection connection = mock(Connection.class);
        TestIo.input("failure", "prepareStatement");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenThrow(new SQLException("prepare down"));

        assertThrows(BackupDatabaseInfraException.class, () -> port.listTables());

        TestIo.output("thrown", true);
    }

    @Test
    void listTables_executeQueryThrows_throwsInfraException() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        TestIo.input("failure", "executeQuery");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenThrow(new SQLException("query down"));

        assertThrows(BackupDatabaseInfraException.class, () -> port.listTables());

        TestIo.output("thrown", true);
    }

    @Test
    void listTables_resultSetNextThrows_throwsInfraException() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);
        TestIo.input("failure", "resultSet.next");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenThrow(new SQLException("next down"));

        assertThrows(BackupDatabaseInfraException.class, () -> port.listTables());

        TestIo.output("thrown", true);
    }

    @Test
    void describeTable_normal_returnsMetadata() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);

        TestIo.input("table", TABLE.getKey());
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(false);

        TableMetadataDomainValueObj result = port.describeTable(TABLE);

        TestIo.output("columns", result.getColumns().size());
        assertNotNull(result);
        assertEquals(TABLE, result.getTable());
        assertTrue(result.getColumns().isEmpty());
        assertTrue(result.getPrimaryKeyColumns().isEmpty());
        assertTrue(result.getReferencedTables().isEmpty());
    }

    @Test
    void describeTable_connectionThrows_throwsInfraException() throws SQLException {
        TestIo.input("failure", "describeTable.connection");
        when(dataSource.getConnection()).thenThrow(new SQLException("conn down"));

        assertThrows(BackupDatabaseInfraException.class, () -> port.describeTable(TABLE));

        TestIo.output("thrown", true);
    }

    @Test
    void readTableRows_normal_returnsRowCount() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);
        RowConsumerDomainPort consumer = row -> {
        };

        TableMetadataDomainValueObj metadata =
                new TableMetadataDomainValueObj(TABLE, List.of("id", "name"), List.of("id"), List.of());

        TestIo.input("columnCount", metadata.getColumns().size());
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.prepareStatement(anyString(), anyInt(), anyInt())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true, false);
        when(rs.getObject(1)).thenReturn("1");
        when(rs.getObject(2)).thenReturn("alice");

        long count = port.readTableRows(TABLE, metadata, consumer);

        TestIo.output("rowCount", count);
        assertEquals(1, count);
        verify(ps).setFetchSize(1000);
        verify(connection).rollback();
        verify(connection).setAutoCommit(true);
    }

    @Test
    void readTableRows_resultSetGetObjectThrows_throwsInfraException() throws SQLException {
        Connection connection = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);
        RowConsumerDomainPort consumer = row -> {
        };

        TableMetadataDomainValueObj metadata =
                new TableMetadataDomainValueObj(TABLE, List.of("id"), List.of("id"), List.of());

        TestIo.input("failure", "resultSet.getObject");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.prepareStatement(anyString(), anyInt(), anyInt())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(true, false);
        when(rs.getObject(1)).thenThrow(new SQLException("getObject down"));

        assertThrows(BackupDatabaseInfraException.class,
                () -> port.readTableRows(TABLE, metadata, consumer));

        TestIo.output("thrown", true);
    }

    @Test
    void readTableRows_connectionThrows_throwsInfraException() throws SQLException {
        TestIo.input("failure", "readTableRows.connection");
        when(dataSource.getConnection()).thenThrow(new SQLException("conn down"));

        TableMetadataDomainValueObj metadata =
                new TableMetadataDomainValueObj(TABLE, List.of("id"), List.of("id"), List.of());

        assertThrows(BackupDatabaseInfraException.class,
                () -> port.readTableRows(TABLE, metadata, row -> {
                }));

        TestIo.output("thrown", true);
    }

    @Test
    void executeScript_null_noOp() {
        TestIo.input("files", "null");
        port.executeScript(null);
        TestIo.output("skipped", true);
    }

    @Test
    void executeScript_empty_noOp() {
        TestIo.input("files", "[]");
        port.executeScript(List.of());
        TestIo.output("skipped", true);
    }

    @Test
    void executeScript_normal_commits() throws SQLException {
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        ScriptFileDomainValueObj file = new ScriptFileDomainValueObj(
                "sql/public/users.sql", List.of("CREATE TABLE users (id int);"));

        TestIo.input("fileCount", 1);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.execute("CREATE TABLE users (id int);")).thenReturn(true);

        port.executeScript(List.of(file));

        TestIo.output("committed", true);
        verify(connection).setAutoCommit(false);
        verify(connection).commit();
        verify(connection).setAutoCommit(true);
    }

    @Test
    void executeScript_statementThrows_rollbackAndThrowsAppException() throws SQLException {
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        ScriptFileDomainValueObj file = new ScriptFileDomainValueObj(
                "sql/public/users.sql", List.of("CREATE TABLE users (id int);"));

        TestIo.input("failure", "statement.execute");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.execute("CREATE TABLE users (id int);"))
                .thenThrow(new SQLException("execute down"));

        assertThrows(BackupImportFailedAppException.class, () -> port.executeScript(List.of(file)));

        TestIo.output("thrown", true);
        verify(connection).rollback();
    }

    @Test
    void executeScript_connectionThrows_throwsInfraException() throws SQLException {
        TestIo.input("failure", "executeScript.connection");
        when(dataSource.getConnection()).thenThrow(new SQLException("conn down"));

        ScriptFileDomainValueObj file = new ScriptFileDomainValueObj(
                "sql/public/users.sql", List.of("CREATE TABLE users (id int);"));

        assertThrows(BackupDatabaseInfraException.class, () -> port.executeScript(List.of(file)));

        TestIo.output("thrown", true);
    }

    @Test
    void executeScript_disableTriggersThrows_continues() throws SQLException {
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        ScriptFileDomainValueObj file = new ScriptFileDomainValueObj(
                "sql/public/users.sql", List.of("CREATE TABLE users (id int);"));

        TestIo.input("failure", "disableTriggers.execute");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.execute("SET session_replication_role = replica;"))
                .thenThrow(new SQLException("disable down"));
        when(statement.execute("CREATE TABLE users (id int);")).thenReturn(true);

        port.executeScript(List.of(file));

        TestIo.output("continued", true);
        verify(connection).commit();
    }

    @Test
    void executeScript_restoreTriggerThrows_continues() throws SQLException {
        Connection connection = mock(Connection.class);
        Statement statement = mock(Statement.class);
        ScriptFileDomainValueObj file = new ScriptFileDomainValueObj(
                "sql/public/users.sql", List.of("CREATE TABLE users (id int);"));

        TestIo.input("failure", "restoreTrigger.execute");
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.getAutoCommit()).thenReturn(true);
        when(connection.createStatement()).thenReturn(statement);
        when(statement.execute("SET session_replication_role = replica;")).thenReturn(true);
        when(statement.execute("CREATE TABLE users (id int);")).thenReturn(true);
        when(statement.execute("RESET session_replication_role;"))
                .thenThrow(new SQLException("restore down"));

        port.executeScript(List.of(file));

        TestIo.output("continued", true);
        verify(connection).commit();
    }

    @Test
    void rollbackQuietly_normal_noThrow() throws Exception {
        Connection connection = mock(Connection.class);

        TestIo.input("invoked", true);
        invokeRollbackQuietly(port, connection);
        TestIo.output("noThrow", true);
        verify(connection).rollback();
    }

    @Test
    void rollbackQuietly_rollbackThrows_noThrow() throws Exception {
        Connection connection = mock(Connection.class);
        doThrow(new SQLException("rollback down")).when(connection).rollback();

        TestIo.input("failure", "rollback");
        invokeRollbackQuietly(port, connection);

        TestIo.output("noThrow", true);
    }

    private static void invokeRollbackQuietly(BackupDatabaseInfraPort port, Connection connection)
            throws Exception {
        Method method = BackupDatabaseInfraPort.class.getDeclaredMethod("rollbackQuietly", Connection.class);
        method.setAccessible(true);
        method.invoke(port, connection);
    }
}
