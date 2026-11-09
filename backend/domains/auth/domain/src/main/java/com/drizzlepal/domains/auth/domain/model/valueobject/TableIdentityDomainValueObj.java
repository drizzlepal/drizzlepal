package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 备份表标识（schema + 表名），用于跨层传递被导出/导入的表身份。
 *
 */
public class TableIdentityDomainValueObj implements DomainValueObject {

    /** 备份表所属 schema 名。 */
    private final String schema;

    /** 备份表名。 */
    private final String table;

    /**
     * 构造备份表标识。
     *
     * @param schema 备份表所属 schema 名
     * @param table  备份表名
     */
    public TableIdentityDomainValueObj(String schema, String table) {
        if (schema == null || schema.isBlank()) {
            throw new IllegalArgumentException("schema 名不能为空");
        }
        if (table == null || table.isBlank()) {
            throw new IllegalArgumentException("表名不能为空");
        }
        this.schema = schema;
        this.table = table;
    }

    /** 获取备份表所属 schema 名。 */
    public String getSchema() {
        return schema;
    }

    /** 获取备份表名。 */
    public String getTable() {
        return table;
    }

    /**
     * 返回 schema.table 形式的限定名（不带引号）。
     *
     * @return 限定名
     */
    public String getKey() {
        return schema + "." + table;
    }

    /**
     * 双引号包裹并转义 SQL 标识符（{@code "} 转 {@code ""}）。
     *
     * @param identifier
     *        标识符（schema/表/列名）
     * @return 双引号包裹后的标识符
     */
    public String quoteIdentifier(boolean schemaOrTable) {
        String identifier = schemaOrTable ? schema : table;
        if (identifier == null || identifier.isEmpty()) {
            throw new IllegalArgumentException("标识符不能为空");
        }
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        TableIdentityDomainValueObj that = (TableIdentityDomainValueObj) o;
        return schema.equals(that.schema) && table.equals(that.table);
    }

    @Override
    public int hashCode() {
        int result = schema.hashCode();
        result = 31 * result + table.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "TableIdentityDomainValueObj{schema='" + schema + "', table='" + table + "'}";
    }

}
