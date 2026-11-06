package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.application.model.ApplicationModel;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 清单内的表级条目（schema + 表名 + 行数）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TableEntryAppModel implements ApplicationModel {

    /** schema 名。 */
    String schema;

    /** 表名。 */
    String table;

    /** 行数。 */
    long rows;

}
