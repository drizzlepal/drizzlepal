package com.drizzlepal.domains.auth.domain.model.valueobject;

/**
 * 备份表标识（schema + 表名），用于跨层传递被导出/导入的表身份。
 *
 * @param schema
 *        schema 名
 * @param table
 *        表名
 */
public record TableIdentity(String schema, String table) {

    /**
     * 构造表标识并校验必填。
     *
     * @param schema
     *        schema 名
     * @param table
     *        表名
     */
    public TableIdentity {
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

}
