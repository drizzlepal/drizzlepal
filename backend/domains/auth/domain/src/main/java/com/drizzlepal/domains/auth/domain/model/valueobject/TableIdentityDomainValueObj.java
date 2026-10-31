package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 备份表标识（schema + 表名），用于跨层传递被导出/导入的表身份。
 *
 * @param schema
 *        schema 名
 * @param table
 *        表名
 */
public record TableIdentityDomainValueObj(String schema, String table) implements DomainValueObject {

    /**
     * 构造表标识并校验必填。
     *
     * @param schema
     *        schema 名
     * @param table
     *        表名
     */
    public TableIdentityDomainValueObj {
        if (schema == null || schema.isBlank()) {
            throw new IllegalArgumentException("schema 名不能为空");
        }
        if (table == null || table.isBlank()) {
            throw new IllegalArgumentException("表名不能为空");
        }
    }

    /**
     * 返回 schema.table 形式的限定名（不带引号）。
     *
     * @return 限定名
     */
    public String key() {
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

}