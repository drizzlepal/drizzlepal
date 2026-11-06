package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 导出阶段的单表 SQL 脚本内容：schema、表名、行数与全部 upsert 语句拼接后的正文。
 */
@AllArgsConstructor
@Data
public class TableSqlFileAppModel implements ApplicationModel {

    /** schema 名。 */
    String schema;

    /** 表名。 */
    String table;

    /** 行数。 */
    long rows;

    /** SQL 脚本内容。 */
    String content;

}
