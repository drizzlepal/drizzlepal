package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

/**
 * 导出阶段的单表 SQL 脚本内容：schema、表名、行数与全部 upsert 语句拼接后的正文。
 *
 * @param schema
 *        schema 名
 * @param table
 *        表名
 * @param rows
 *        该表导出行数
 * @param content
 *        脚本正文（不含文件头注释）
 */
public record TableSqlFileAppModel(String schema, String table, long rows, String content) implements ApplicationModel {

    /**
     * 构造表脚本内容并校验必填。
     *
     * @param schema
     *        schema 名
     * @param table
     *        表名
     * @param rows
     *        该表导出行数
     * @param content
     *        脚本正文
     */
    public TableSqlFileAppModel {
        if (schema == null || schema.isBlank()) {
            throw new IllegalArgumentException("schema 名不能为空");
        }
        if (table == null || table.isBlank()) {
            throw new IllegalArgumentException("表名不能为空");
        }
        if (content == null) {
            throw new IllegalArgumentException("脚本正文不能为空");
        }
    }

}
