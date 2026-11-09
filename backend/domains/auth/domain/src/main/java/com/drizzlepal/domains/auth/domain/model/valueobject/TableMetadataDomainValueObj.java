package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * 备份表元数据：表标识 + 列名列表（按物理列顺序） + 主键列列表 + 外键引用的父表列表。
 *
 */
public class TableMetadataDomainValueObj implements DomainValueObject {

    /** 备份表标识（schema + 表名）。 */
    private final TableIdentityDomainValueObj table;

    /** 列名列表（按物理列顺序）。 */
    private final List<String> columns;

    /** 主键列列表。 */
    private final List<String> primaryKeyColumns;

    /** 外键引用的父表列表。 */
    private final List<TableIdentityDomainValueObj> referencedTables;

    /**
     * 构造备份表元数据。
     *
     * @param table            备份表标识（schema + 表名）
     * @param columns          列名列表（按物理列顺序）
     * @param primaryKeyColumns 主键列列表
     * @param referencedTables 外键引用的父表列表
     */
    public TableMetadataDomainValueObj(TableIdentityDomainValueObj table, List<String> columns,
            List<String> primaryKeyColumns,
            List<TableIdentityDomainValueObj> referencedTables) {
        if (table == null) {
            throw new IllegalArgumentException("表标识不能为空");
        }
        this.table = table;
        this.columns = columns == null ? List.of() : List.copyOf(columns);
        this.primaryKeyColumns = primaryKeyColumns == null ? List.of() : List.copyOf(primaryKeyColumns);
        this.referencedTables = referencedTables == null ? List.of() : List.copyOf(referencedTables);
    }

    /** 获取备份表标识。 */
    public TableIdentityDomainValueObj getTable() {
        return table;
    }

    /** 获取列名列表。 */
    public List<String> getColumns() {
        return columns;
    }

    /** 获取主键列列表。 */
    public List<String> getPrimaryKeyColumns() {
        return primaryKeyColumns;
    }

    /** 获取外键引用的父表列表。 */
    public List<TableIdentityDomainValueObj> getReferencedTables() {
        return referencedTables;
    }

    /**
     * 是否存在主键（决定 upsert 冲突子句形态）。
     *
     * @return 有主键返回 true，无主键返回 false
     */
    public boolean hasPrimaryKey() {
        return !primaryKeyColumns.isEmpty();
    }

    /** 单条 INSERT 语句最多包含的行数。 */
    public static final int MAX_ROWS_PER_STATEMENT = 500;

    /** 单条 INSERT 语句的最大字节数（UTF-8）。 */
    public static final int MAX_BYTES_PER_STATEMENT = 500 * 1024;

    /**
     * 将多行数据分批生成 INSERT 语句。
     *
     * @param rows 行数据列表，每行是一个 Object[] 数组
     * @return INSERT 语句列表
     */
    public List<String> generateInserts(List<Object[]> rows) {
        List<String> statements = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return statements;
        }
        List<Object[]> batch = new ArrayList<>();
        int batchBytes = 0;
        for (Object[] row : rows) {
            int rowBytes = valueTuple(row).getBytes(StandardCharsets.UTF_8).length;
            if (!batch.isEmpty()
                    && (batch.size() >= MAX_ROWS_PER_STATEMENT || batchBytes + rowBytes > MAX_BYTES_PER_STATEMENT)) {
                statements.add(generateInsert(batch));
                batch.clear();
                batchBytes = 0;
            }
            batch.add(row);
            batchBytes += rowBytes;
        }
        if (!batch.isEmpty()) {
            statements.add(generateInsert(batch));
        }
        return statements;
    }

    /**
     * 将一批行数据生成单条 INSERT 语句。
     *
     * @param batch 批量行数据
     * @return INSERT 语句
     */
    public String generateInsert(List<Object[]> batch) {
        if (this == null || this.getColumns().isEmpty()) {
            throw new IllegalArgumentException("表元数据或列信息不能为空");
        }
        if (batch == null || batch.isEmpty()) {
            throw new IllegalArgumentException("批量行数据不能为空");
        }
        StringBuilder sql = new StringBuilder(insertHeader());
        for (int i = 0; i < batch.size(); i++) {
            if (i > 0) {
                sql.append(',');
            }
            sql.append(valueTuple(batch.get(i)));
        }
        sql.append(conflictClause());
        return sql.toString();
    }

    /**
     * 双引号包裹并转义 SQL 标识符（{@code "} 转 {@code ""}）。
     *
     * @param identifier
     *        标识符（schema/表/列名）
     * @return 双引号包裹后的标识符
     */
    public String quoteIdentifier(String identifier) {
        if (identifier == null || identifier.isEmpty()) {
            throw new IllegalArgumentException("标识符不能为空");
        }
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    /**
     * 把单个值序列化为 SQL 字面量。
     *
     * <p>
     * 规则：null → {@code NULL}；String/Character → 单引号转义（{@code '} →
     * {@code ''}，含反斜杠时 改用 {@code E'...'} 并把 {@code \} 加倍）；Number/Boolean →
     * 字面量；byte[] → 形如 {@code '\x'} + 十六进制的字面量；java.sql 与 java.time 时间类型 → 带引号
     * ISO 文本；其他 → 带引号 toString。
     * </p>
     *
     * @param value
     *        任意单元格值
     * @return SQL 字面量文本
     */
    public String literal(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof byte[] bytes) {
            return byteLiteral(bytes);
        }
        if (value instanceof String || value instanceof Character) {
            return stringLiteral(value.toString());
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Timestamp timestamp) {
            return stringLiteral(timestamp.toLocalDateTime().toString());
        }
        if (value instanceof Date date) {
            return stringLiteral(date.toLocalDate().toString());
        }
        if (value instanceof Time time) {
            return stringLiteral(time.toLocalTime().toString());
        }
        return stringLiteral(value.toString());
    }

    private String insertHeader() {
        TableIdentityDomainValueObj table = this.getTable();
        StringBuilder header = new StringBuilder("INSERT INTO ").append(quoteIdentifier(table.getSchema())).append('.')
                .append(quoteIdentifier(table.getTable())).append(" (");
        appendQuotedList(header, this.getColumns());
        return header.append(") VALUES ").toString();
    }

    private String conflictClause() {
        List<String> primaryKeyColumns = this.getPrimaryKeyColumns();
        if (primaryKeyColumns.isEmpty()) {
            return " ON CONFLICT DO NOTHING;";
        }
        StringBuilder clause = new StringBuilder(" ON CONFLICT (");
        appendQuotedList(clause, primaryKeyColumns);
        clause.append(") DO UPDATE SET ");
        List<String> updateColumns = new ArrayList<>(this.getColumns());
        updateColumns.removeAll(primaryKeyColumns);
        if (updateColumns.isEmpty()) {
            updateColumns = List.of(primaryKeyColumns.get(0));
        }
        for (int i = 0; i < updateColumns.size(); i++) {
            if (i > 0) {
                clause.append(", ");
            }
            String column = quoteIdentifier(updateColumns.get(i));
            clause.append(column).append("=EXCLUDED.").append(column);
        }
        return clause.append(';').toString();
    }

    private String valueTuple(Object[] row) {
        if (row == null || row.length != this.getColumns().size()) {
            int actual = row == null ? 0 : row.length;
            throw new IllegalArgumentException("行数据列数(" + actual + ")与表列数(" + this.getColumns().size() + ")不一致");
        }
        StringBuilder tuple = new StringBuilder("(");
        for (int i = 0; i < row.length; i++) {
            if (i > 0) {
                tuple.append(',');
            }
            tuple.append(literal(row[i]));
        }
        return tuple.append(')').toString();
    }

    private void appendQuotedList(StringBuilder target, List<String> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                target.append(',');
            }
            target.append(quoteIdentifier(values.get(i)));
        }
    }

    private String stringLiteral(String value) {
        String escaped = value.replace("'", "''");
        if (value.indexOf('\\') < 0) {
            return "'" + escaped + "'";
        }
        return "E'" + escaped.replace("\\", "\\\\") + "'";
    }

    private String byteLiteral(byte[] bytes) {
        return "'\\x" + HexFormat.of().formatHex(bytes) + "'";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TableMetadataDomainValueObj that = (TableMetadataDomainValueObj) o;
        return table.equals(that.table) && columns.equals(that.columns)
                && primaryKeyColumns.equals(that.primaryKeyColumns)
                && referencedTables.equals(that.referencedTables);
    }

    @Override
    public int hashCode() {
        int result = table.hashCode();
        result = 31 * result + columns.hashCode();
        result = 31 * result + primaryKeyColumns.hashCode();
        result = 31 * result + referencedTables.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "TableMetadataDomainValueObj{table=" + table + ", columns=" + columns + ", primaryKeyColumns="
                + primaryKeyColumns + ", referencedTables=" + referencedTables + "}";
    }

}
