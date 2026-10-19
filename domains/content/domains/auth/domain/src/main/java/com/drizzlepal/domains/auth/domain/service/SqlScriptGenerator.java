package com.drizzlepal.domains.auth.domain.service;

import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentity;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableMetadata;

/**
 * 备份 upsert SQL 生成器（纯静态工具）：按表元数据与行数据生成
 * {@code INSERT INTO "schema"."table" ("c1",...) VALUES (...),(...);} 形态的多行批量语句。
 *
 * <p>
 * 冲突子句：有主键生成 {@code ON CONFLICT (pk...) DO UPDATE SET "c"=EXCLUDED."c"}（不含主键列），
 * 无主键表生成 {@code ON CONFLICT DO NOTHING}；单批最多 {@link #MAX_ROWS_PER_STATEMENT} 行或
 * {@link #MAX_BYTES_PER_STATEMENT} 字节。值序列化规则见 {@link #literal(Object)}。
 * </p>
 */
public final class SqlScriptGenerator {

    /** 单条 INSERT 语句最多包含的行数。 */
    public static final int MAX_ROWS_PER_STATEMENT = 500;

    /** 单条 INSERT 语句的最大字节数（UTF-8）。 */
    public static final int MAX_BYTES_PER_STATEMENT = 500 * 1024;

    private SqlScriptGenerator() { }

    /**
     * 按批次限制把多行拆成多条多行 INSERT 语句。
     *
     * @param metadata
     *        表元数据（表标识、列、主键）
     * @param rows
     *        行数据列表（每行列数须与元数据列数一致）
     * @return upsert 语句列表；行列表为空时返回空列表
     */
    public static List<String> generateInserts(TableMetadata metadata, List<Object[]> rows) {
        List<String> statements = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return statements;
        }
        List<Object[]> batch = new ArrayList<>();
        int batchBytes = 0;
        for (Object[] row : rows) {
            int rowBytes = valueTuple(metadata, row).getBytes(StandardCharsets.UTF_8).length;
            if (!batch.isEmpty() && (batch.size() >= MAX_ROWS_PER_STATEMENT
                    || batchBytes + rowBytes > MAX_BYTES_PER_STATEMENT)) {
                statements.add(generateInsert(metadata, batch));
                batch.clear();
                batchBytes = 0;
            }
            batch.add(row);
            batchBytes += rowBytes;
        }
        if (!batch.isEmpty()) {
            statements.add(generateInsert(metadata, batch));
        }
        return statements;
    }

    /**
     * 生成单条多行 INSERT upsert 语句（不做批次拆分，行数由调用方保证）。
     *
     * @param metadata
     *        表元数据（表标识、列、主键）
     * @param batch
     *        同一批次的行数据
     * @return 以分号结尾的 INSERT 语句
     */
    public static String generateInsert(TableMetadata metadata, List<Object[]> batch) {
        if (metadata == null || metadata.columns().isEmpty()) {
            throw new IllegalArgumentException("表元数据或列信息不能为空");
        }
        if (batch == null || batch.isEmpty()) {
            throw new IllegalArgumentException("批量行数据不能为空");
        }
        StringBuilder sql = new StringBuilder(insertHeader(metadata));
        for (int i = 0; i < batch.size(); i++) {
            if (i > 0) {
                sql.append(',');
            }
            sql.append(valueTuple(metadata, batch.get(i)));
        }
        sql.append(conflictClause(metadata));
        return sql.toString();
    }

    /**
     * 双引号包裹并转义 SQL 标识符（{@code "} 转 {@code ""}）。
     *
     * @param identifier
     *        标识符（schema/表/列名）
     * @return 双引号包裹后的标识符
     */
    public static String quoteIdentifier(String identifier) {
        if (identifier == null || identifier.isEmpty()) {
            throw new IllegalArgumentException("标识符不能为空");
        }
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    /**
     * 把单个值序列化为 SQL 字面量。
     *
     * <p>
     * 规则：null → {@code NULL}；String/Character → 单引号转义（{@code '} → {@code ''}，含反斜杠时
     * 改用 {@code E'...'} 并把 {@code \} 加倍）；Number/Boolean → 字面量；byte[] → 形如
     * {@code '\x'} + 十六进制的字面量；java.sql 与 java.time 时间类型 → 带引号 ISO 文本；其他 → 带引号 toString。
     * </p>
     *
     * @param value
     *        任意单元格值
     * @return SQL 字面量文本
     */
    public static String literal(Object value) {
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

    private static String insertHeader(TableMetadata metadata) {
        TableIdentity table = metadata.table();
        StringBuilder header = new StringBuilder("INSERT INTO ").append(quoteIdentifier(table.schema())).append('.')
                .append(quoteIdentifier(table.table())).append(" (");
        appendQuotedList(header, metadata.columns());
        return header.append(") VALUES ").toString();
    }

    private static String conflictClause(TableMetadata metadata) {
        List<String> primaryKeyColumns = metadata.primaryKeyColumns();
        if (primaryKeyColumns.isEmpty()) {
            return " ON CONFLICT DO NOTHING;";
        }
        StringBuilder clause = new StringBuilder(" ON CONFLICT (");
        appendQuotedList(clause, primaryKeyColumns);
        clause.append(") DO UPDATE SET ");
        List<String> updateColumns = new ArrayList<>(metadata.columns());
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

    private static String valueTuple(TableMetadata metadata, Object[] row) {
        if (row == null || row.length != metadata.columns().size()) {
            int actual = row == null ? 0 : row.length;
            throw new IllegalArgumentException(
                    "行数据列数(" + actual + ")与表列数(" + metadata.columns().size() + ")不一致");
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

    private static void appendQuotedList(StringBuilder target, List<String> values) {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                target.append(',');
            }
            target.append(quoteIdentifier(values.get(i)));
        }
    }

    private static String stringLiteral(String value) {
        String escaped = value.replace("'", "''");
        if (value.indexOf('\\') < 0) {
            return "'" + escaped + "'";
        }
        return "E'" + escaped.replace("\\", "\\\\") + "'";
    }

    private static String byteLiteral(byte[] bytes) {
        return "'\\x" + HexFormat.of().formatHex(bytes) + "'";
    }

}
